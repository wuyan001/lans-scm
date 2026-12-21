package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.entity.HycSyncLog;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapper.HycSyncIdempotencyMapper;
import com.lans.scm.hycsync.mapper.HycSyncLogMapper;
import com.lans.scm.hycsync.model.HycAdapterMode;
import com.lans.scm.hycsync.model.HycBizType;
import com.lans.scm.hycsync.model.HycSyncDirection;
import com.lans.scm.hycsync.model.HycSyncStatus;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Idempotency ledger and audit log. For the outbound write-back it is the state machine store:
 * <pre>
 * PROCESSING ──(freeze + SENDING)──▶ SENDING ──▶ SUCCESS | FAILED | VERIFY_REQUIRED
 *      ▲                                 │
 *      └── FAILED (controlled retry)     └── stale after a crash → VERIFY_REQUIRED (recovered)
 * </pre>
 * {@code claimToken} carries the claim ownership; {@code payloadHash} is only the frozen payload
 * hash. SUCCESS / SENDING / VERIFY_REQUIRED rows are never re-claimed automatically.
 */
@Slf4j
@Service
public class HycSyncAuditService {
    private static final int MAX_ERROR_LEN = 1000;
    /** Worst case of one push: 60s timeout + parsing; after this a PROCESSING/SENDING row is stale. */
    private static final long STALE_CLAIM_MS = 20 * 60 * 1000L;
    public static final String MANUAL_CONFIRMED_ABSENT = "MANUAL_CONFIRMED_ABSENT";
    public static final String RECOVERED_STALE_SENDING = "RECOVERED_STALE_SENDING";

    private final HycSyncIdempotencyMapper idempotencyMapper;
    private final HycSyncLogMapper logMapper;
    private final ObjectMapper objectMapper;

    public HycSyncAuditService(
            HycSyncIdempotencyMapper idempotencyMapper,
            HycSyncLogMapper logMapper,
            ObjectMapper objectMapper
    ) {
        this.idempotencyMapper = idempotencyMapper;
        this.logMapper = logMapper;
        this.objectMapper = objectMapper;
    }

    public Optional<HycSyncIdempotency> findIdempotency(int enterpriseId, HycBizType bizType, String externalKey) {
        HycSyncIdempotency row = idempotencyMapper.selectOne(new LambdaQueryWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, bizType.name())
                .eq(HycSyncIdempotency::getExternalKey, externalKey)
                .last("LIMIT 1"));
        return Optional.ofNullable(row);
    }

    public List<HycSyncIdempotency> listIdempotencyByStatus(int enterpriseId, HycBizType bizType, HycSyncStatus status) {
        return idempotencyMapper.selectList(new LambdaQueryWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, bizType.name())
                .eq(HycSyncIdempotency::getStatus, status.name()));
    }

    public List<HycSyncIdempotency> listIdempotencyByBizType(int enterpriseId, HycBizType bizType) {
        return idempotencyMapper.selectList(new LambdaQueryWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, bizType.name()));
    }

    /** Prefix of the idempotency key used when the outbound write-back runs in FAKE mode. */
    public static final String SIMULATED_KEY_PREFIX = "FAKE:";

    public static String outboundIdempotencyKey(HycAdapterMode adapterMode, String outboundCode) {
        return adapterMode == HycAdapterMode.FAKE ? SIMULATED_KEY_PREFIX + outboundCode : outboundCode;
    }

    public static boolean isSimulatedKey(String externalKey) {
        return externalKey != null && externalKey.startsWith(SIMULATED_KEY_PREFIX);
    }

    // ------------------------------------------------------------------ outbound state machine

    /**
     * Claims an outbound: a fresh row, or a FAILED row, or a PROCESSING row whose lease expired.
     * SENDING / VERIFY_REQUIRED / SUCCESS / SKIPPED are never claimed again.
     */
    public Optional<String> tryClaimOutbound(int enterpriseId, String idempotencyKey, Long lansId) {
        Date now = new Date();

        String claimToken = UUID.randomUUID().toString();
        Date claimUntil = new Date(now.getTime() + STALE_CLAIM_MS);
        HycSyncIdempotency claim = new HycSyncIdempotency();
        claim.setEnterpriseId(enterpriseId);
        claim.setBizType(HycBizType.SALE_OUTBOUND.name());
        claim.setExternalKey(idempotencyKey);
        claim.setLansId(lansId);
        claim.setStatus(HycSyncStatus.PROCESSING.name());
        claim.setClaimToken(claimToken);
        claim.setClaimUntil(claimUntil);
        claim.setRetryCount(0);
        claim.setUpdateTime(now);
        try {
            idempotencyMapper.insert(claim);
            return Optional.of(claimToken);
        } catch (DuplicateKeyException ignored) {
            int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                    .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                    .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                    .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                    .and(w -> w.eq(HycSyncIdempotency::getStatus, HycSyncStatus.FAILED.name())
                            .or(p -> p.eq(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name())
                                    .and(q -> q.isNull(HycSyncIdempotency::getClaimUntil)
                                            .or().lt(HycSyncIdempotency::getClaimUntil, now))))
                    .set(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name())
                    .set(HycSyncIdempotency::getClaimToken, claimToken)
                    .set(HycSyncIdempotency::getClaimUntil, claimUntil)
                    .set(HycSyncIdempotency::getLansId, lansId)
                    .set(HycSyncIdempotency::getPayloadHash, null)
                    .set(HycSyncIdempotency::getRequestPayload, null)
                    .set(HycSyncIdempotency::getHycBillId, null)
                    .set(HycSyncIdempotency::getLastError, null)
                    .set(HycSyncIdempotency::getUpdateTime, now));
            return updated == 1 ? Optional.of(claimToken) : Optional.empty();
        }
    }

    /** Freezes the official request and enters SENDING. From here on the request is sent once. */
    public boolean markSending(int enterpriseId, String idempotencyKey, String claimToken, String frozenJson,
                               String payloadHash, String targetBookId) {
        Date now = new Date();
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name())
                .eq(HycSyncIdempotency::getClaimToken, claimToken)
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.SENDING.name())
                .set(HycSyncIdempotency::getRequestPayload, frozenJson)
                .set(HycSyncIdempotency::getPayloadHash, payloadHash)
                .set(HycSyncIdempotency::getTargetBookId, targetBookId)
                .set(HycSyncIdempotency::getSentAt, now)
                .set(HycSyncIdempotency::getClaimUntil, new Date(now.getTime() + STALE_CLAIM_MS))
                .set(HycSyncIdempotency::getUpdateTime, now));
        return updated == 1;
    }

    public boolean completeOutboundClaim(
            int enterpriseId,
            String idempotencyKey,
            String claimToken,
            Long lansId,
            String hycBillId,
            String hycBillNo,
            String payloadHash
    ) {
        Date now = new Date();
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .in(HycSyncIdempotency::getStatus, HycSyncStatus.SENDING.name(), HycSyncStatus.PROCESSING.name())
                .eq(HycSyncIdempotency::getClaimToken, claimToken)
                .set(HycSyncIdempotency::getLansId, lansId)
                .set(HycSyncIdempotency::getHycBillId, hycBillId)
                .set(HycSyncIdempotency::getHycBillNo, hycBillNo)
                .set(HycSyncIdempotency::getPayloadHash, payloadHash)
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.SUCCESS.name())
                .set(HycSyncIdempotency::getLastError, null)
                .set(HycSyncIdempotency::getClaimToken, null)
                .set(HycSyncIdempotency::getClaimUntil, null)
                .set(HycSyncIdempotency::getUpdateTime, now));
        return updated == 1;
    }

    /** Outcome of marking an outbound claim as failed. */
    public record FailClaimOutcome(boolean owned, int retryCount) {
    }

    public FailClaimOutcome failOutboundClaim(
            int enterpriseId,
            String idempotencyKey,
            String claimToken,
            Long lansId,
            String payloadHash,
            String lastError
    ) {
        Date now = new Date();
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .in(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name(), HycSyncStatus.SENDING.name())
                .eq(HycSyncIdempotency::getClaimToken, claimToken)
                .set(HycSyncIdempotency::getLansId, lansId)
                .set(HycSyncIdempotency::getPayloadHash, payloadHash)
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.FAILED.name())
                .set(HycSyncIdempotency::getLastError, truncate(lastError, MAX_ERROR_LEN))
                .setSql("retryCount = COALESCE(retryCount, 0) + 1")
                .set(HycSyncIdempotency::getClaimToken, null)
                .set(HycSyncIdempotency::getClaimUntil, null)
                .set(HycSyncIdempotency::getUpdateTime, now));
        if (updated == 0) {
            return new FailClaimOutcome(false, currentRetryCount(enterpriseId, idempotencyKey));
        }
        return new FailClaimOutcome(true, Math.max(1, currentRetryCount(enterpriseId, idempotencyKey)));
    }

    /**
     * SENDING → VERIFY_REQUIRED: the request may already have created the bill. The frozen payload
     * (already stored by {@link #markSending}) is kept for the compensation query.
     */
    public boolean markVerifyRequired(int enterpriseId, String idempotencyKey, String claimToken, Long lansId,
                                      String payloadHash, String lastError) {
        Date now = new Date();
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.SENDING.name())
                .eq(HycSyncIdempotency::getClaimToken, claimToken)
                .set(HycSyncIdempotency::getLansId, lansId)
                .set(HycSyncIdempotency::getPayloadHash, payloadHash)
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.VERIFY_REQUIRED.name())
                .set(HycSyncIdempotency::getLastError, truncate(lastError, MAX_ERROR_LEN))
                .setSql("retryCount = COALESCE(retryCount, 0) + 1")
                .set(HycSyncIdempotency::getClaimToken, null)
                .set(HycSyncIdempotency::getClaimUntil, null)
                .set(HycSyncIdempotency::getUpdateTime, now));
        return updated == 1;
    }

    /**
     * Rows left in SENDING by a crash or a hung send: once older than the lease they are moved to
     * VERIFY_REQUIRED (never re-sent) so the operator can run the compensation query.
     */
    public int recoverStaleSending(int enterpriseId) {
        Date staleThreshold = new Date(System.currentTimeMillis() - STALE_CLAIM_MS);
        List<HycSyncIdempotency> stale = idempotencyMapper.selectList(new LambdaQueryWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.SENDING.name())
                .lt(HycSyncIdempotency::getSentAt, staleThreshold));
        int moved = 0;
        for (HycSyncIdempotency row : stale) {
            moved += idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                    .eq(HycSyncIdempotency::getId, row.getId())
                    .lt(HycSyncIdempotency::getSentAt, staleThreshold)
                    .eq(HycSyncIdempotency::getStatus, HycSyncStatus.SENDING.name())
                    .set(HycSyncIdempotency::getStatus, HycSyncStatus.VERIFY_REQUIRED.name())
                    .set(HycSyncIdempotency::getLastError,
                            truncate(RECOVERED_STALE_SENDING + ": " + row.getExternalKey(), MAX_ERROR_LEN))
                    .set(HycSyncIdempotency::getClaimToken, null)
                    .set(HycSyncIdempotency::getClaimUntil, null)
                    .set(HycSyncIdempotency::getUpdateTime, new Date()));
        }
        if (moved > 0) {
            log.warn("Moved {} stale SENDING outbound(s) to VERIFY_REQUIRED for enterpriseId={}", moved, enterpriseId);
        }
        return moved;
    }

    /** Controlled confirmation: the compensation query found the bill. VERIFY_REQUIRED → SUCCESS. */
    public HycSyncIdempotency confirmVerified(int enterpriseId, String idempotencyKey, String operator,
                                              String hycBillId, String hycBillNo) {
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.VERIFY_REQUIRED.name())
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.SUCCESS.name())
                .set(HycSyncIdempotency::getHycBillId, hycBillId)
                .set(HycSyncIdempotency::getHycBillNo, hycBillNo)
                .set(HycSyncIdempotency::getLastError, null)
                .set(HycSyncIdempotency::getVerifiedAt, new Date())
                .set(HycSyncIdempotency::getVerifiedBy, operator)
                .set(HycSyncIdempotency::getUpdateTime, new Date()));
        if (updated != 1) {
            throw new HycSyncException("VERIFY_STATE_CHANGED",
                    "Outbound " + idempotencyKey + " is no longer VERIFY_REQUIRED; reload and check again");
        }
        return findIdempotency(enterpriseId, HycBizType.SALE_OUTBOUND, idempotencyKey).orElseThrow();
    }

    /**
     * Controlled confirmation: the compensation query found nothing, so the bill was not created.
     * VERIFY_REQUIRED → FAILED, which makes a (manual or scheduled) retry legitimate.
     */
    public HycSyncIdempotency confirmAbsent(int enterpriseId, String idempotencyKey, String operator, String note) {
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.VERIFY_REQUIRED.name())
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.FAILED.name())
                .set(HycSyncIdempotency::getLastError,
                        truncate(MANUAL_CONFIRMED_ABSENT + ": " + (note == null || note.isBlank() ? "confirmed by operator" : note),
                                MAX_ERROR_LEN))
                .setSql("retryCount = COALESCE(retryCount, 0) + 1")
                .set(HycSyncIdempotency::getVerifiedAt, new Date())
                .set(HycSyncIdempotency::getVerifiedBy, operator)
                .set(HycSyncIdempotency::getUpdateTime, new Date()));
        if (updated != 1) {
            throw new HycSyncException("VERIFY_STATE_CHANGED",
                    "Outbound " + idempotencyKey + " is no longer VERIFY_REQUIRED; reload and check again");
        }
        return findIdempotency(enterpriseId, HycBizType.SALE_OUTBOUND, idempotencyKey).orElseThrow();
    }

    private int currentRetryCount(int enterpriseId, String idempotencyKey) {
        return findIdempotency(enterpriseId, HycBizType.SALE_OUTBOUND, idempotencyKey)
                .map(row -> row.getRetryCount() == null ? 0 : row.getRetryCount())
                .orElse(0);
    }

    /** Outbound codes of the tenant that were really (non-simulated) pushed to HYC. */
    public Set<String> listRealSucceededOutboundKeys(int enterpriseId) {
        return listIdempotencyByStatus(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncStatus.SUCCESS)
                .stream()
                .map(HycSyncIdempotency::getExternalKey)
                .filter(key -> !isSimulatedKey(key))
                .collect(Collectors.toSet());
    }

    public List<String> listVerifyRequiredCodes(int enterpriseId) {
        return listIdempotencyByStatus(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncStatus.VERIFY_REQUIRED)
                .stream()
                .map(HycSyncIdempotency::getExternalKey)
                .filter(key -> !isSimulatedKey(key))
                .sorted()
                .toList();
    }

    // ------------------------------------------------------------------ generic idempotency (master data, orders)

    public HycSyncIdempotency upsertIdempotency(
            int enterpriseId,
            HycBizType bizType,
            String externalKey,
            Long lansId,
            String hycBillNo,
            String payloadHash,
            HycSyncStatus status,
            String lastError,
            boolean incrementRetry
    ) {
        return upsertIdempotency(enterpriseId, bizType, externalKey, lansId, hycBillNo, payloadHash, status,
                lastError, incrementRetry, null);
    }

    /** Same as {@link #upsertIdempotency(int, HycBizType, String, Long, String, String, HycSyncStatus, String, boolean)} with the last synced payload. */
    public HycSyncIdempotency upsertIdempotency(
            int enterpriseId,
            HycBizType bizType,
            String externalKey,
            Long lansId,
            String hycBillNo,
            String payloadHash,
            HycSyncStatus status,
            String lastError,
            boolean incrementRetry,
            String requestPayload
    ) {
        HycSyncIdempotency existing = findIdempotency(enterpriseId, bizType, externalKey).orElse(null);
        if (existing == null) {
            HycSyncIdempotency created = new HycSyncIdempotency();
            created.setEnterpriseId(enterpriseId);
            created.setBizType(bizType.name());
            created.setExternalKey(externalKey);
            created.setLansId(lansId);
            created.setHycBillNo(hycBillNo);
            created.setPayloadHash(payloadHash);
            created.setStatus(status.name());
            created.setRetryCount(incrementRetry ? 1 : 0);
            created.setLastError(truncate(lastError, MAX_ERROR_LEN));
            created.setRequestPayload(requestPayload);
            try {
                idempotencyMapper.insert(created);
                return created;
            } catch (DuplicateKeyException race) {
                existing = findIdempotency(enterpriseId, bizType, externalKey).orElseThrow(() -> race);
            }
        }
        if (lansId != null) {
            existing.setLansId(lansId);
        }
        if (hycBillNo != null) {
            existing.setHycBillNo(hycBillNo);
        }
        if (payloadHash != null) {
            existing.setPayloadHash(payloadHash);
        }
        if (requestPayload != null) {
            existing.setRequestPayload(requestPayload);
        }
        existing.setStatus(status.name());
        if (incrementRetry) {
            int current = existing.getRetryCount() == null ? 0 : existing.getRetryCount();
            existing.setRetryCount(current + 1);
        }
        existing.setLastError(truncate(lastError, MAX_ERROR_LEN));
        idempotencyMapper.updateById(existing);
        return existing;
    }

    /** Last synced payload of a record (e.g. the goods flags used by the outbound pre-check). */
    public String lastRequestPayload(int enterpriseId, HycBizType bizType, String externalKey) {
        return findIdempotency(enterpriseId, bizType, externalKey)
                .map(HycSyncIdempotency::getRequestPayload)
                .orElse(null);
    }

    // ------------------------------------------------------------------ logs

    public void recordLog(
            int enterpriseId,
            HycBizType syncType,
            HycSyncDirection direction,
            String bizKey,
            HycSyncStatus status,
            int retryCount,
            Object requestPayload,
            Object responsePayload,
            String errorMessage,
            long durationMs
    ) {
        HycSyncLog logRow = new HycSyncLog();
        logRow.setEnterpriseId(enterpriseId);
        logRow.setSyncType(syncType.name());
        logRow.setDirection(direction.name());
        logRow.setBizKey(bizKey);
        logRow.setStatus(status.name());
        logRow.setRetryCount(retryCount);
        logRow.setRequestPayload(serializeNullable(requestPayload));
        logRow.setResponsePayload(serializeNullable(responsePayload));
        logRow.setErrorMessage(truncate(errorMessage, MAX_ERROR_LEN));
        logRow.setDurationMs(Math.max(0L, durationMs));
        logMapper.insert(logRow);
    }

    public Page<HycSyncLog> queryLogs(
            int enterpriseId,
            long currentPage,
            long pageSize,
            String syncType,
            String status,
            String bizKey
    ) {
        LambdaQueryWrapper<HycSyncLog> wrapper = new LambdaQueryWrapper<HycSyncLog>()
                .eq(HycSyncLog::getEnterpriseId, enterpriseId)
                .orderByDesc(HycSyncLog::getId);
        if (syncType != null && !syncType.isBlank()) {
            wrapper.eq(HycSyncLog::getSyncType, syncType.trim().toUpperCase());
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(HycSyncLog::getStatus, status.trim().toUpperCase());
        }
        if (bizKey != null && !bizKey.isBlank()) {
            wrapper.like(HycSyncLog::getBizKey, bizKey.trim());
        }
        return logMapper.selectPage(new Page<>(Math.max(1L, currentPage), Math.max(1L, pageSize)), wrapper);
    }

    public Optional<HycSyncLog> findLogById(int enterpriseId, Long logId) {
        HycSyncLog row = logMapper.selectOne(new LambdaQueryWrapper<HycSyncLog>()
                .eq(HycSyncLog::getEnterpriseId, enterpriseId)
                .eq(HycSyncLog::getId, logId)
                .last("LIMIT 1"));
        return Optional.ofNullable(row);
    }

    public String payloadHash(Object payload) {
        String json = serializeNullable(payload);
        if (json == null) {
            return null;
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(json.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    public String serialize(Object value) {
        return serializeNullable(value);
    }

    private String serializeNullable(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof String s) {
            return s;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            return String.valueOf(value);
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null || value.length() <= maxLen) {
            return value;
        }
        return value.substring(0, maxLen);
    }
}
