package com.lans.scm.hycsync.web;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.util.Date;
import java.util.List;

public final class HycWebDto {
    private HycWebDto() {
    }

    /** Secret fields are only ever exposed as "configured" flags plus a masked hint. */
    public record HycConfigView(
            Long id,
            Integer enterpriseId,
            String baseUrl,
            String bookId,
            String appKey,
            String appSecretMasked,
            boolean hasAppSecret,
            String adapterMode,
            String protocol,
            Integer timeoutMs,
            Integer maxRetries,
            String tokenMode,
            boolean hasCertificate,
            String certificateMasked,
            boolean hasEncryptKey,
            String encryptKeyMasked,
            boolean hasOpenToken,
            String openTokenMasked,
            Long credentialVersion,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date outboundEnabledFrom,
            Boolean enabled,
            Boolean syncGoods,
            Boolean syncSupplier,
            Boolean syncWarehouse,
            Boolean syncCustomer,
            Boolean syncSaleOrder,
            Boolean syncSaleOutbound,
            String masterCron,
            String orderCron,
            String outboundCron,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastGoodsSyncAt,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastSupplierSyncAt,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastWarehouseSyncAt,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastCustomerSyncAt,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastOrderSyncAt,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastOutboundSyncAt,
            String ticketCallbackPath
    ) {
    }

    /**
     * @param clearCertificate  explicit clear flag (blank input keeps the stored value)
     * @param clearEncryptKey   explicit clear flag
     * @param clearOpenToken    explicit clear flag
     */
    public record HycConfigSaveRequest(
            String baseUrl,
            String bookId,
            String appKey,
            String appSecret,
            String adapterMode,
            String protocol,
            String tokenMode,
            String certificate,
            String encryptKey,
            String openToken,
            Boolean clearCertificate,
            Boolean clearEncryptKey,
            Boolean clearOpenToken,
            Integer timeoutMs,
            Integer maxRetries,
            Boolean enabled,
            Boolean syncGoods,
            Boolean syncSupplier,
            Boolean syncWarehouse,
            Boolean syncCustomer,
            Boolean syncSaleOrder,
            Boolean syncSaleOutbound,
            String outboundEnabledFrom,
            String masterCron,
            String orderCron,
            String outboundCron
    ) {
        @Override public String toString() { return "HycConfigSaveRequest[redacted]"; }
    }

    /** Unsaved override for the four-stage connection test. */
    public record HycConfigTestRequest(
            String baseUrl,
            String bookId,
            String appKey,
            String appSecret,
            String adapterMode,
            String protocol,
            String tokenMode,
            String certificate,
            String encryptKey,
            String openToken,
            Integer timeoutMs,
            Integer maxRetries
    ) {
        @Override public String toString() { return "HycConfigTestRequest[redacted]"; }
    }

    public record HycMappingSaveRequest(
            Long id,
            String mappingType,
            String hycKey,
            String lansValue,
            String lansLabel,
            Boolean isDefault,
            Boolean enabled,
            String remark
    ) {
    }

    public record HycMappingDeleteRequest(Long id) {
    }

    public record HycSyncTriggerRequest(String scope, Boolean fullSync) {
    }

    public record HycSyncRetryRequest(Long logId, String bizType, String externalKey) {
    }

    /** Authorization panel: ticket freshness, token validity and the last sanitized error. */
    public record HycAuthStatusView(
            Integer enterpriseId,
            String tokenMode,
            boolean configComplete,
            String configHint,
            boolean hasCertificate,
            boolean hasEncryptKey,
            boolean hasOpenToken,
            Long credentialVersion,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date ticketAt,
            boolean ticketFresh,
            String ticketMessageId,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date accessUntil,
            boolean accessTokenValid,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date refreshUntil,
            boolean refreshTokenValid,
            String orgId,
            String userId,
            boolean ready,
            String lastErrorCode,
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastErrorAt,
            String ticketCallbackPath
    ) {
    }

    public record HycResendTicketResult(boolean ok, String code, String message) {
    }

    /** {@code action}: CHECK (default) | CONFIRM_CREATED | CONFIRM_ABSENT. */
    public record HycOutboundVerifyRequest(String externalKey, String action, String note) {
    }

    public record HycOutboundVerifyResult(
            String externalKey,
            String statusBefore,
            String statusAfter,
            String action,
            boolean found,
            int matchCount,
            List<com.lans.scm.hycsync.model.HycSaleOutboundRecord> matches,
            String recommendation,
            String message,
            String hycBillId,
            String hycBillNo
    ) {
    }

    public record FieldMismatch(
            String code,
            String field,
            String hycValue,
            String lansValue
    ) {
    }

    public record EntityReconcileDiff(
            String entityType,
            int hycCount,
            int lansCount,
            int matchedCount,
            List<String> missingInLans,
            List<String> extraInLans,
            List<FieldMismatch> fieldMismatches
    ) {
        public boolean isBalanced() {
            return missingInLans.isEmpty() && extraInLans.isEmpty() && fieldMismatches.isEmpty();
        }
    }

    public record OutboundWritebackReconcile(
            int totalSyncOutbounds,
            int writtenBackCount,
            List<String> pendingOrFailedCodes,
            List<String> verifyRequiredCodes
    ) {
        public boolean isBalanced() {
            return pendingOrFailedCodes.isEmpty() && verifyRequiredCodes.isEmpty();
        }
    }

    public record HycReconcileReport(
            boolean balanced,
            String checkedAt,
            int enterpriseId,
            List<EntityReconcileDiff> entities,
            OutboundWritebackReconcile outboundWriteback
    ) {
    }
}
