package com.lans.scm.hycsync.auth;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.hycsync.crypto.HycSecretCipher;
import com.lans.scm.hycsync.entity.HycAuthState;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.mapper.HycAuthStateMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence of the Chanjet authorization state ({@code hyc_auth_state}), one row per LANS tenant.
 * All ciphertext handling is concentrated here; callers only see plaintext at the moment of use.
 */
@Service
public class HycAuthStateService {
    /** Official appTicket validity: 30 minutes, pushed about every 10 minutes. */
    public static final Duration TICKET_TTL = Duration.ofMinutes(30);

    private final HycAuthStateMapper mapper;
    private final HycSecretCipher cipher;

    public HycAuthStateService(HycAuthStateMapper mapper, HycSecretCipher cipher) {
        this.mapper = mapper;
        this.cipher = cipher;
    }

    public enum TicketSaveResult {
        SAVED,
        DUPLICATE,
        STALE
    }

    public Optional<HycAuthState> find(int enterpriseId) {
        return Optional.ofNullable(mapper.selectById(enterpriseId));
    }

    /** The row counts only when it belongs to the configured app and credential version. */
    public Optional<HycAuthState> findMatching(int enterpriseId, String appKey, long credentialVersion) {
        return find(enterpriseId).filter(row -> appKey != null && appKey.equals(row.getAppKey())
                && row.getCredentialVersion() != null && row.getCredentialVersion() == credentialVersion);
    }

    public static boolean ticketFresh(HycAuthState row, Instant now) {
        return row != null && row.getAppTicketEncrypted() != null && row.getTicketAt() != null
                && now.isBefore(row.getTicketAt().toInstant().plus(TICKET_TTL));
    }

    public static boolean accessValid(HycAuthState row, Instant now) {
        return row != null && row.getAccessTokenEncrypted() != null && row.getAccessUntil() != null
                && now.isBefore(row.getAccessUntil().toInstant());
    }

    public static boolean refreshValid(HycAuthState row, Instant now) {
        return row != null && row.getRefreshTokenEncrypted() != null && row.getRefreshUntil() != null
                && now.isBefore(row.getRefreshUntil().toInstant());
    }

    public String decryptTicket(HycAuthState row) {
        return row == null || row.getAppTicketEncrypted() == null ? null : cipher.decrypt(row.getAppTicketEncrypted());
    }

    public String decryptAccess(HycAuthState row) {
        return row == null || row.getAccessTokenEncrypted() == null ? null : cipher.decrypt(row.getAccessTokenEncrypted());
    }

    public String decryptRefresh(HycAuthState row) {
        return row == null || row.getRefreshTokenEncrypted() == null ? null : cipher.decrypt(row.getRefreshTokenEncrypted());
    }

    /**
     * Short database lease. The first claimant inserts the row; a concurrent claimant only wins
     * when the stored lease already expired. The HTTP exchange runs outside any transaction.
     */
    public boolean tryAcquireLock(int enterpriseId, String appKey, long credentialVersion, String lockOwner, Date lockUntil) {
        mapper.ensureCurrent(enterpriseId, appKey, credentialVersion);
        Date now = new Date();
        int updated = mapper.update(null, new LambdaUpdateWrapper<HycAuthState>()
                .eq(HycAuthState::getEnterpriseId, enterpriseId)
                .and(w -> w.isNull(HycAuthState::getLockUntil).or().lt(HycAuthState::getLockUntil, now))
                .set(HycAuthState::getLockOwner, lockOwner)
                .set(HycAuthState::getLockUntil, lockUntil)
                .eq(HycAuthState::getAppKey, appKey)
                .eq(HycAuthState::getCredentialVersion, credentialVersion)
                .set(HycAuthState::getUpdateTime, now));
        return updated == 1;
    }

    public boolean releaseLock(int enterpriseId, String lockOwner) {
        return mapper.releaseLock(enterpriseId, lockOwner) == 1;
    }

    public boolean writeTokens(int enterpriseId, String lockOwner, long credentialVersion, long tokenVersion,
                               String accessToken, Date accessUntil, String refreshToken, Date refreshUntil,
                               String orgId, String userId) {
        try {
            return mapper.writeTokens(enterpriseId, lockOwner, credentialVersion, tokenVersion,
                    cipher.encrypt(accessToken), accessUntil,
                    refreshToken == null ? null : cipher.encrypt(refreshToken), refreshUntil,
                    orgId, userId) == 1;
        } catch (DuplicateKeyException ex) {
            recordError(enterpriseId, lockOwner, "DUPLICATE_AUTH");
            throw new com.lans.scm.hycsync.exception.HycBoundaryException(
                    "DUPLICATE_AUTH", "This Chanjet authorization is already bound to another enterprise");
        }
    }

    public void recordError(int enterpriseId, String lockOwner, String errorCode) {
        mapper.recordErrorUnderLock(enterpriseId, lockOwner, sanitizeCode(errorCode));
    }

    public boolean clearTicket(String usedId, int enterpriseId, String lockOwner, String errorCode) {
        return mapper.clearTicketUnderLock(usedId, enterpriseId, lockOwner, sanitizeCode(errorCode)) == 1;
    }

    public boolean clearRefresh(int enterpriseId, String lockOwner, String errorCode) {
        return mapper.clearRefreshUnderLock(enterpriseId, lockOwner, sanitizeCode(errorCode)) == 1;
    }

    /**
     * Business reply says the token is void: only the token actually used is dropped. A token
     * refreshed meanwhile by another worker (different ciphertext) is kept.
     */
    public void invalidateAccess(int enterpriseId, String usedPlainToken) {
        if (usedPlainToken == null) {
            return;
        }
        HycAuthState row = mapper.selectById(enterpriseId);
        if (row == null || row.getAccessTokenEncrypted() == null) {
            return;
        }
        String stored;
        try {
            stored = cipher.decrypt(row.getAccessTokenEncrypted());
        } catch (RuntimeException ex) {
            return;
        }
        if (usedPlainToken.equals(stored)) {
            mapper.invalidateAccessIfSame(enterpriseId, row.getAccessTokenEncrypted());
        }
    }

    /** Credential changed: the whole authorization relationship is void. */
    public void resetState(int enterpriseId) {
        mapper.deleteById(enterpriseId);
    }

    public String newLockOwner() {
        return "lock-" + UUID.randomUUID();
    }

    /**
     * Ticket callback write: ticket columns only, de-duplicated by message id, older platform
     * timestamps never overwrite a newer ticket.
     */
    public TicketSaveResult saveTicket(HycSyncConfig config, String appTicket, String messageId, Date platformTime) {
        int enterpriseId = config.getEnterpriseId();
        long credentialVersion = config.getCredentialVersion() == null ? 0L : config.getCredentialVersion();
        if (platformTime == null || messageId == null || messageId.length() > 128
                || platformTime.toInstant().isAfter(Instant.now().plusSeconds(300))) {
            throw new com.lans.scm.hycsync.exception.HycBoundaryException("INVALID_TICKET", "Invalid ticket id or time");
        }
        mapper.ensureCurrent(enterpriseId, config.getAppKey(), credentialVersion);
        if (mapper.updateTicket(enterpriseId, cipher.encrypt(appTicket), platformTime, messageId,
                config.getAppKey(), credentialVersion) == 1) return TicketSaveResult.SAVED;
        return findMatching(enterpriseId, config.getAppKey(), credentialVersion)
                .filter(row -> messageId.equals(row.getTicketMessageId())).isPresent()
                ? TicketSaveResult.DUPLICATE : TicketSaveResult.STALE;
    }

    private static String sanitizeCode(String code) {
        if (code == null) {
            return "UNKNOWN";
        }
        String cleaned = code.replaceAll("[^A-Za-z0-9_.-]", "");
        return cleaned.isEmpty() ? "UNKNOWN" : cleaned.substring(0, Math.min(64, cleaned.length()));
    }
}
