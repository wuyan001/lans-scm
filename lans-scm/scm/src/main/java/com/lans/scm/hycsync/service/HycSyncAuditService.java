package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.entity.HycSyncLog;
import com.lans.scm.hycsync.mapper.HycSyncIdempotencyMapper;
import com.lans.scm.hycsync.mapper.HycSyncLogMapper;
import com.lans.scm.hycsync.model.HycAdapterMode;
import com.lans.scm.hycsync.model.HycBizType;
import com.lans.scm.hycsync.model.HycSyncDirection;
import com.lans.scm.hycsync.model.HycSyncStatus;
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

@Service
public class HycSyncAuditService {
    private static final int MAX_ERROR_LEN = 1000;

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

    /**
     * Prefix of the idempotency key used when the outbound write-back runs
     * against the simulated (cassette) adapter. Simulated and real write-backs
     * never share an idempotency row, so a drill in FAKE mode can never mark a
     * real outbound as already pushed.
     */
    public static final String SIMULATED_KEY_PREFIX = "FAKE:";

    /**
     * Idempotency key of an outbound write-back: the outbound code itself for
     * the real adapter, a namespaced key for the simulated adapter.
     */
    public static String outboundIdempotencyKey(HycAdapterMode adapterMode, String outboundCode) {
        return adapterMode == HycAdapterMode.FAKE ? SIMULATED_KEY_PREFIX + outboundCode : outboundCode;
    }

    /** True when the key belongs to the simulated adapter namespace. */
    public static boolean isSimulatedKey(String externalKey) {
        return externalKey != null && externalKey.startsWith(SIMULATED_KEY_PREFIX);
    }

    // Must cover the worst case of one push: maxRetries auth attempts plus
    // maxRetries authorized attempts (60s timeout each) and their backoff.
    private static final long STALE_CLAIM_MS = 20 * 60 * 1000L;

    public Optional<String> tryClaimOutbound(int enterpriseId, String idempotencyKey, Long lansId) {
        Date now = new Date();
        Date staleThreshold = new Date(now.getTime() - STALE_CLAIM_MS);
        String claimToken = "claim:" + UUID.randomUUID();
        HycSyncIdempotency claim = new HycSyncIdempotency();
        claim.setEnterpriseId(enterpriseId);
        claim.setBizType(HycBizType.SALE_OUTBOUND.name());
        claim.setExternalKey(idempotencyKey);
        claim.setLansId(lansId);
        claim.setPayloadHash(claimToken);
        claim.setStatus(HycSyncStatus.PROCESSING.name());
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
                                    .lt(HycSyncIdempotency::getUpdateTime, staleThreshold)))
                    .set(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name())
                    .set(HycSyncIdempotency::getPayloadHash, claimToken)
                    .set(HycSyncIdempotency::getLansId, lansId)
                    .set(HycSyncIdempotency::getUpdateTime, now));
            return updated == 1 ? Optional.of(claimToken) : Optional.empty();
        }
    }

    public boolean completeOutboundClaim(
            int enterpriseId,
            String idempotencyKey,
            String claimToken,
            Long lansId,
            String hycBillNo,
            String payloadHash
    ) {
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name())
                .eq(HycSyncIdempotency::getPayloadHash, claimToken)
                .set(HycSyncIdempotency::getLansId, lansId)
                .set(HycSyncIdempotency::getHycBillNo, hycBillNo)
                .set(HycSyncIdempotency::getPayloadHash, payloadHash)
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.SUCCESS.name())
                .set(HycSyncIdempotency::getLastError, null)
                .set(HycSyncIdempotency::getUpdateTime, new Date()));
        return updated == 1;
    }

    /** Outcome of marking an outbound claim as failed. */
    public record FailClaimOutcome(boolean owned, int retryCount) {
    }

    /**
     * Marks the claim as failed and increments its retry count.
     * <p>
     * {@code owned} is false when this worker no longer owns the claim (its
     * lease expired and a newer worker took it over, or the row was completed
     * meanwhile). The stale worker must then not audit the attempt as FAILED;
     * {@code retryCount} is the row's current count for information only.
     */
    public FailClaimOutcome failOutboundClaim(
            int enterpriseId,
            String idempotencyKey,
            String claimToken,
            Long lansId,
            String payloadHash,
            String lastError
    ) {
        int updated = idempotencyMapper.update(null, new LambdaUpdateWrapper<HycSyncIdempotency>()
                .eq(HycSyncIdempotency::getEnterpriseId, enterpriseId)
                .eq(HycSyncIdempotency::getBizType, HycBizType.SALE_OUTBOUND.name())
                .eq(HycSyncIdempotency::getExternalKey, idempotencyKey)
                .eq(HycSyncIdempotency::getStatus, HycSyncStatus.PROCESSING.name())
                .eq(HycSyncIdempotency::getPayloadHash, claimToken)
                .set(HycSyncIdempotency::getLansId, lansId)
                .set(HycSyncIdempotency::getPayloadHash, payloadHash)
                .set(HycSyncIdempotency::getStatus, HycSyncStatus.FAILED.name())
                .set(HycSyncIdempotency::getLastError, truncate(lastError, MAX_ERROR_LEN))
                .setSql("retryCount = COALESCE(retryCount, 0) + 1")
                .set(HycSyncIdempotency::getUpdateTime, new Date()));
        if (updated == 0) {
            return new FailClaimOutcome(false, currentRetryCount(enterpriseId, idempotencyKey));
        }
        return new FailClaimOutcome(true, Math.max(1, currentRetryCount(enterpriseId, idempotencyKey)));
    }

    private int currentRetryCount(int enterpriseId, String idempotencyKey) {
        return findIdempotency(enterpriseId, HycBizType.SALE_OUTBOUND, idempotencyKey)
                .map(row -> row.getRetryCount() == null ? 0 : row.getRetryCount())
                .orElse(0);
    }

    /**
     * Outbound codes of the tenant that were really (non-simulated) pushed to
     * HYC. Simulated-adapter records never count as written back.
     */
    public Set<String> listRealSucceededOutboundKeys(int enterpriseId) {
        return listIdempotencyByStatus(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncStatus.SUCCESS)
                .stream()
                .map(HycSyncIdempotency::getExternalKey)
                .filter(key -> !isSimulatedKey(key))
                .collect(Collectors.toSet());
    }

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
        existing.setStatus(status.name());
        if (incrementRetry) {
            int current = existing.getRetryCount() == null ? 0 : existing.getRetryCount();
            existing.setRetryCount(current + 1);
        }
        existing.setLastError(truncate(lastError, MAX_ERROR_LEN));
        idempotencyMapper.updateById(existing);
        return existing;
    }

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
        HycSyncLog log = new HycSyncLog();
        log.setEnterpriseId(enterpriseId);
        log.setSyncType(syncType.name());
        log.setDirection(direction.name());
        log.setBizKey(bizKey);
        log.setStatus(status.name());
        log.setRetryCount(retryCount);
        log.setRequestPayload(serializeNullable(requestPayload));
        log.setResponsePayload(serializeNullable(responsePayload));
        log.setErrorMessage(truncate(errorMessage, MAX_ERROR_LEN));
        log.setDurationMs(Math.max(0L, durationMs));
        logMapper.insert(log);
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
