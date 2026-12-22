package com.lans.scm.hycsync.auth;

import com.lans.scm.hycsync.adapter.HycHttp;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.entity.HycAuthState;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.HycConnectionSpec;
import com.lans.scm.hycsync.model.HycToken;
import com.lans.scm.hycsync.model.HycTokenMode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * openToken lifecycle for the Chanjet enterprise self-built app.
 * <pre>
 * validate mode + credentials (reject before any request)
 *   → STATIC: configured token
 *   → read hyc_auth_state for (enterpriseId, appKey, credentialVersion)
 *   → valid accessToken → done
 *   → acquire short DB lease (poll briefly when another worker holds it)
 *   → re-read under lease → valid refreshToken → GET /auth/v2/refreshToken (rotation, atomic store)
 *   → otherwise exchange: certificate (+ appTicket for the "high" level) → POST generateToken
 *   → atomic write-back checked on lockOwner + credentialVersion + tokenVersion
 * </pre>
 * Ephemeral specs (unsaved "test connection" overrides) never read or write {@code hyc_auth_state}
 * except to borrow a fresh ticket that belongs to the same app, and keep the token in memory only.
 */
@Slf4j
@Component
public class ChanjetTokenProvider {
    private static final Duration RENEW_BEFORE = Duration.ofHours(1);
    private static final Duration DEFAULT_TTL = Duration.ofHours(1);
    private static final long LOCK_LEASE_SECONDS = 90;

    private final HycAuthStateService stateService;
    private final ChanjetAuthProtocol protocol;
    private final HycPayloadParser parser;
    private long busyWaitMs = 5_000L;
    private long busyPollMs = 250L;

    public ChanjetTokenProvider(HycAuthStateService stateService, ChanjetAuthProtocol protocol,
                                HycPayloadParser parser) {
        this.stateService = stateService;
        this.protocol = protocol;
        this.parser = parser;
    }

    void setBusyWait(long waitMs, long pollMs) {
        this.busyWaitMs = waitMs;
        this.busyPollMs = pollMs;
    }

    /** Effective mode; AUTO derives from the configured credentials and rejects incomplete sets. */
    public HycTokenMode resolveMode(HycConnectionSpec spec) {
        HycTokenMode configured = spec.tokenMode() == null ? HycTokenMode.AUTO : spec.tokenMode();
        boolean hasCertificate = notBlank(spec.certificate());
        boolean hasEncryptKey = notBlank(spec.encryptKey());
        boolean hasOpenToken = notBlank(spec.openToken());
        return switch (configured) {
            case TICKET -> HycTokenMode.TICKET;
            case CERTIFICATE -> HycTokenMode.CERTIFICATE;
            case STATIC -> HycTokenMode.STATIC;
            case AUTO -> {
                if (hasCertificate) {
                    yield hasEncryptKey ? HycTokenMode.TICKET : HycTokenMode.CERTIFICATE;
                }
                if (hasOpenToken && !hasEncryptKey) {
                    yield HycTokenMode.STATIC;
                }
                throw new HycBoundaryException("AUTH_CONFIG_INVALID",
                        "AUTO token mode needs certificate (+ message key) or a static openToken; configure one of them");
            }
        };
    }

    /** Rejects an incomplete credential set before any request is sent. */
    public void requireConfigured(HycConnectionSpec spec) {
        HycTokenMode mode = resolveMode(spec);
        if (!notBlank(spec.appKey()) || !notBlank(spec.appSecret())) {
            throw new HycBoundaryException("AUTH_CONFIG_INVALID", "appKey and appSecret are required");
        }
        switch (mode) {
            case TICKET -> {
                require(notBlank(spec.certificate()), "certificate (软证书) is required for TICKET mode");
                require(notBlank(spec.encryptKey()), "encryptKey (消息密钥) is required for TICKET mode");
            }
            case CERTIFICATE -> require(notBlank(spec.certificate()), "certificate (软证书) is required for CERTIFICATE mode");
            case STATIC -> require(notBlank(spec.openToken()), "openToken (静态 Token) is required for STATIC mode");
            case AUTO -> throw new HycBoundaryException("AUTH_CONFIG_INVALID", "AUTO must resolve to a concrete mode");
        }
    }

    public String requireToken(HycConnectionSpec spec) {
        requireConfigured(spec);
        HycTokenMode mode = resolveMode(spec);
        if (mode == HycTokenMode.STATIC) {
            return spec.openToken();
        }
        if (spec.ephemeral() || spec.enterpriseId() == null) {
            return ephemeralToken(spec, mode);
        }
        return persistentToken(spec, mode);
    }

    /** Business reply says the token is void: drop only that token, then the next call re-acquires. */
    public void invalidateAccess(HycConnectionSpec spec, String usedToken) {
        if (spec.ephemeral() || spec.enterpriseId() == null || usedToken == null || resolveMode(spec) == HycTokenMode.STATIC) {
            return;
        }
        try {
            stateService.invalidateAccess(spec.enterpriseId(), usedToken);
        } catch (RuntimeException ex) {
            log.warn("Could not invalidate the Chanjet access token ({})", ex.getClass().getSimpleName());
        }
    }

    // ------------------------------------------------------------------ persistent (database-backed)

    private String persistentToken(HycConnectionSpec spec, HycTokenMode mode) {
        int enterpriseId = spec.enterpriseId();
        String appKey = spec.appKey();
        long credentialVersion = spec.credentialVersion() == null ? 0L : spec.credentialVersion();
        Instant now = Instant.now();

        HycAuthState state = stateService.findMatching(enterpriseId, appKey, credentialVersion).orElse(null);
        if (HycAuthStateService.accessValid(state, now)) {
            return stateService.decryptAccess(state);
        }

        String lockOwner = stateService.newLockOwner();
        Date lockUntil = Date.from(now.plusSeconds(LOCK_LEASE_SECONDS));
        if (!stateService.tryAcquireLock(enterpriseId, appKey, credentialVersion, lockOwner, lockUntil)) {
            return waitForOtherWorker(spec, enterpriseId, appKey, credentialVersion);
        }
        try {
            state = stateService.findMatching(enterpriseId, appKey, credentialVersion).orElse(null);
            if (HycAuthStateService.accessValid(state, now)) {
                return stateService.decryptAccess(state);
            }
            if (HycAuthStateService.refreshValid(state, now)) {
                try {
                    return refresh(spec, state, lockOwner, credentialVersion);
                } catch (HycBoundaryException ex) {
                    if ("AUTH_BUSY".equals(ex.getCode()) || "DUPLICATE_AUTH".equals(ex.getCode())) throw ex;
                    log.warn("Chanjet refresh rejected ({})", ex.getCode());
                } catch (HycSyncException ex) {
                    log.warn("Chanjet refreshToken failed ({}); falling back to a ticket/certificate exchange",
                            ex.getCode());
                }
            }
            return exchange(spec, state, lockOwner, credentialVersion, enterpriseId);
        } finally {
            stateService.releaseLock(enterpriseId, lockOwner);
        }
    }

    private String waitForOtherWorker(HycConnectionSpec spec, int enterpriseId, String appKey, long credentialVersion) {
        long deadline = System.currentTimeMillis() + busyWaitMs;
        do {
            try {
                Thread.sleep(busyPollMs);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                break;
            }
            HycAuthState state = stateService.findMatching(enterpriseId, appKey, credentialVersion).orElse(null);
            if (HycAuthStateService.accessValid(state, Instant.now())) {
                return stateService.decryptAccess(state);
            }
        } while (System.currentTimeMillis() < deadline);
        throw new HycBoundaryException("AUTH_BUSY", "another instance holds the Chanjet token lease for enterpriseId="
                + spec.enterpriseId());
    }

    private String refresh(HycConnectionSpec spec, HycAuthState state, String lockOwner, long credentialVersion) {
        int enterpriseId = spec.enterpriseId();
        String oldRefresh = stateService.decryptRefresh(state);
        // A lost response may already have rotated this token. Consume it before I/O.
        if (!stateService.clearRefresh(enterpriseId, lockOwner, "REFRESH_PENDING")) {
            throw new HycBoundaryException("AUTH_BUSY", "Lost token lease");
        }
        HycHttp.HttpReply reply = protocol.refreshToken(spec, oldRefresh);
        if (!reply.is2xx()) throw new HycBoundaryException("AUTH_HTTP_" + reply.status(), "Refresh rejected");
        HycToken token;
        try {
            token = parser.parseRefreshedToken(reply.body());
        } catch (HycBoundaryException ex) {
            String code = ex.getCode();
            if (isExplicitAuthCode(code)) {
                stateService.clearRefresh(enterpriseId, lockOwner, code);
            }
            stateService.recordError(enterpriseId, lockOwner, code);
            throw ex;
        }
        String refreshToStore = token.refreshToken() != null ? token.refreshToken() : oldRefresh;
        Date refreshUntilToStore = token.refreshToken() != null ? null : state.getRefreshUntil();
        if (!store(enterpriseId, lockOwner, credentialVersion, state, token, refreshToStore, refreshUntilToStore, Instant.now())) {
            return afterLostLock(spec, enterpriseId);
        }
        log.info("Chanjet openToken refreshed for enterpriseId={} (access valid {}s)", enterpriseId, token.expiresIn());
        return token.accessToken();
    }

    private String exchange(HycConnectionSpec spec, HycAuthState state, String lockOwner, long credentialVersion,
                            int enterpriseId) {
        HycTokenMode mode = resolveMode(spec);
        String appTicket = null;
        if (mode == HycTokenMode.TICKET) {
            Instant now = Instant.now();
            if (state == null || state.getAppTicketEncrypted() == null) {
                stateService.recordError(enterpriseId, lockOwner, "TICKET_MISSING");
                throw new HycBoundaryException("TICKET_MISSING",
                        "no appTicket has been received yet for enterpriseId=" + enterpriseId);
            }
            if (!HycAuthStateService.ticketFresh(state, now)) {
                stateService.recordError(enterpriseId, lockOwner, "TICKET_EXPIRED");
                throw new HycBoundaryException("TICKET_EXPIRED",
                        "the latest appTicket for enterpriseId=" + enterpriseId + " is older than 30 minutes");
            }
            appTicket = stateService.decryptTicket(state);
        }
        HycHttp.HttpReply reply = protocol.generateToken(spec, appTicket);
        HycToken token = parseGenerateReply(reply, enterpriseId, lockOwner, state.getTicketMessageId());
        if (!store(enterpriseId, lockOwner, credentialVersion, state, token, token.refreshToken(), null, Instant.now())) {
            return afterLostLock(spec, enterpriseId);
        }
        log.info("Chanjet openToken exchanged for enterpriseId={} mode={} (access valid {}s)",
                enterpriseId, mode, token.expiresIn());
        return token.accessToken();
    }

    private HycToken parseGenerateReply(HycHttp.HttpReply reply, int enterpriseId, String lockOwner, String usedId) {
        if (reply.status() == 404) {
            stateService.recordError(enterpriseId, lockOwner, "AUTH_HTTP_404");
            throw new HycBoundaryException("AUTH_HTTP_404",
                    "Chanjet generateToken is not reachable at this path (HTTP 404)");
        }
        HycToken token;
        try {
            token = parser.parseGeneratedToken(reply.body());
        } catch (HycBoundaryException ex) {
            String code = ex.getCode();
            if ("AUTH_4041".equals(code)) {
                stateService.clearTicket(usedId, enterpriseId, lockOwner, code);
            }
            if (code == null || !code.startsWith("AUTH_")) {
                // unreadable / empty body: report the HTTP status, never the body
                code = reply.is2xx() ? "AUTH_MALFORMED" : "AUTH_HTTP_" + reply.status();
                stateService.recordError(enterpriseId, lockOwner, code);
                throw new HycBoundaryException(code,
                        "Chanjet generateToken replied HTTP " + reply.status() + " without a readable token");
            }
            stateService.recordError(enterpriseId, lockOwner, code);
            throw ex;
        } catch (RuntimeException ex) {
            stateService.recordError(enterpriseId, lockOwner, "AUTH_HTTP_" + reply.status());
            throw new HycBoundaryException("AUTH_HTTP_" + reply.status(),
                    "Chanjet generateToken replied HTTP " + reply.status() + " without a readable token");
        }
        if (!reply.is2xx()) {
            stateService.recordError(enterpriseId, lockOwner, "AUTH_HTTP_" + reply.status());
            throw new HycBoundaryException("AUTH_HTTP_" + reply.status(),
                    "Chanjet generateToken replied HTTP " + reply.status());
        }
        return token;
    }

    /** Lease lost while writing: the other worker owns the outcome; use what it stored if valid. */
    private String afterLostLock(HycConnectionSpec spec, int enterpriseId) {
        HycAuthState latest = stateService.findMatching(enterpriseId, spec.appKey(),
                spec.credentialVersion() == null ? 0L : spec.credentialVersion()).orElse(null);
        if (HycAuthStateService.accessValid(latest, Instant.now())) {
            return stateService.decryptAccess(latest);
        }
        throw new HycBoundaryException("AUTH_BUSY", "the Chanjet token lease was taken over by another worker");
    }

    private boolean store(int enterpriseId, String lockOwner, long credentialVersion, HycAuthState snapshot,
                          HycToken token, String refreshToStore, Date refreshUntilOverride, Instant now) {
        Duration life = life(token.expiresIn());
        Date accessUntil = Date.from(now.plus(life).minus(early(life)));
        Date refreshUntil;
        if (refreshUntilOverride != null) {
            refreshUntil = refreshUntilOverride;
        } else if (refreshToStore == null) {
            refreshUntil = null;
        } else {
            Duration refreshLife = token.refreshExpiresIn() > 0 ? Duration.ofSeconds(token.refreshExpiresIn()) : life;
            refreshUntil = Date.from(now.plus(refreshLife).minus(early(refreshLife)));
        }
        long tokenVersion = snapshot == null || snapshot.getTokenVersion() == null ? 0L : snapshot.getTokenVersion();
        return stateService.writeTokens(enterpriseId, lockOwner, credentialVersion, tokenVersion,
                token.accessToken(), accessUntil, refreshToStore, refreshUntil, token.orgId(), token.userId());
    }

    // ------------------------------------------------------------------ ephemeral (unsaved overrides)

    private String ephemeralToken(HycConnectionSpec spec, HycTokenMode mode) {
        String appTicket = null;
        if (mode == HycTokenMode.TICKET) {
            HycAuthState saved = null;
            if (spec.enterpriseId() != null) {
                saved = stateService.findMatching(spec.enterpriseId(), spec.appKey(),
                        spec.credentialVersion() == null ? 0L : spec.credentialVersion()).orElse(null);
            }
            if (!HycAuthStateService.ticketFresh(saved, Instant.now())) {
                throw new HycBoundaryException(saved == null || saved.getAppTicketEncrypted() == null
                        ? "TICKET_MISSING" : "TICKET_EXPIRED",
                        "no fresh appTicket is available for the unsaved test credentials");
            }
            appTicket = stateService.decryptTicket(saved);
        }
        HycHttp.HttpReply reply = protocol.generateToken(spec, appTicket);
        if (!reply.is2xx()) throw new HycBoundaryException("AUTH_HTTP_" + reply.status(), "Exchange rejected");
        HycToken token;
        try {
            token = parser.parseGeneratedToken(reply.body());
        } catch (HycBoundaryException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new HycBoundaryException("AUTH_HTTP_" + reply.status(),
                    "Chanjet generateToken replied HTTP " + reply.status() + " without a readable token");
        }
        return token.accessToken();
    }

    // ------------------------------------------------------------------ helpers

    /** Platform-stated auth refusals (4041, 14002, 4002 ...); transport failures are not "explicit". */
    private static boolean isExplicitAuthCode(String code) {
        return code != null && code.startsWith("AUTH_") && !code.startsWith("AUTH_HTTP");
    }

    private static Duration life(long seconds) {
        return seconds > 0 ? Duration.ofSeconds(seconds) : DEFAULT_TTL;
    }

    static Duration early(Duration life) {
        Duration tenth = life.dividedBy(10);
        return tenth.compareTo(RENEW_BEFORE) < 0 ? tenth : RENEW_BEFORE;
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new HycBoundaryException("AUTH_CONFIG_INVALID", message);
        }
    }
}
