package com.lans.scm.hycsync.web;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.util.Date;
import java.util.List;

public final class HycWebDto {
    private HycWebDto() {
    }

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
            @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8") Date lastOutboundSyncAt
    ) {
    }

    public record HycConfigSaveRequest(
            String baseUrl,
            String bookId,
            String appKey,
            String appSecret,
            String adapterMode,
            String protocol,
            Integer timeoutMs,
            Integer maxRetries,
            Boolean enabled,
            Boolean syncGoods,
            Boolean syncSupplier,
            Boolean syncWarehouse,
            Boolean syncCustomer,
            Boolean syncSaleOrder,
            Boolean syncSaleOutbound,
            String masterCron,
            String orderCron,
            String outboundCron
    ) {
    }

    public record HycConfigTestRequest(
            String baseUrl,
            String bookId,
            String appKey,
            String appSecret,
            String adapterMode,
            Integer timeoutMs,
            Integer maxRetries
    ) {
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
            List<String> pendingOrFailedCodes
    ) {
        public boolean isBalanced() {
            return pendingOrFailedCodes.isEmpty();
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
