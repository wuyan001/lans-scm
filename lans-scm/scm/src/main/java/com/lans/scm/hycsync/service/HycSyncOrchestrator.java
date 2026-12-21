package com.lans.scm.hycsync.service;

import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.entity.HycSyncLog;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.model.*;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class HycSyncOrchestrator {
    private static final DateTimeFormatter HYC_TS_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.of("Asia/Shanghai"));

    private final HycConfigService configService;
    private final HycMasterDataSyncService masterDataSyncService;
    private final HycSaleOrderSyncService saleOrderSyncService;
    private final HycOutboundWritebackService outboundWritebackService;
    private final HycSyncAuditService auditService;

    public HycSyncOrchestrator(
            HycConfigService configService,
            HycMasterDataSyncService masterDataSyncService,
            HycSaleOrderSyncService saleOrderSyncService,
            HycOutboundWritebackService outboundWritebackService,
            HycSyncAuditService auditService
    ) {
        this.configService = configService;
        this.masterDataSyncService = masterDataSyncService;
        this.saleOrderSyncService = saleOrderSyncService;
        this.outboundWritebackService = outboundWritebackService;
        this.auditService = auditService;
    }

    public Map<String, Object> trigger(int enterpriseId, HycSyncScope scope, boolean fullSync) {
        HycSyncConfig config = configService.requireConfigEntity(enterpriseId);
        requireGlobalSwitch(config);
        HycConnectionSpec spec = configService.toConnectionSpec(config);
        HycMappingTable mappingTable = configService.loadMappingTable(enterpriseId);

        Map<String, Object> results = new LinkedHashMap<>();
        results.put("scope", scope.name());
        results.put("fullSync", fullSync);
        Map<String, HycSyncSummary> summaries = new LinkedHashMap<>();

        if (shouldExecute(config, scope, HycSyncScope.GOODS, config.getSyncGoods())) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastGoodsSyncAt());
            HycSyncSummary summary = runArchive(enterpriseId, HycBizType.GOODS,
                    () -> masterDataSyncService.syncGoods(enterpriseId, spec, mappingTable, since));
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.GOODS, startedAt);
            }
            summaries.put(HycBizType.GOODS.name(), summary);
        }
        if (shouldExecute(config, scope, HycSyncScope.SUPPLIER, config.getSyncSupplier())) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastSupplierSyncAt());
            HycSyncSummary summary = runArchive(enterpriseId, HycBizType.SUPPLIER,
                    () -> masterDataSyncService.syncSuppliers(enterpriseId, spec, mappingTable, since));
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.SUPPLIER, startedAt);
            }
            summaries.put(HycBizType.SUPPLIER.name(), summary);
        }
        if (shouldExecute(config, scope, HycSyncScope.WAREHOUSE, config.getSyncWarehouse())) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastWarehouseSyncAt());
            HycSyncSummary summary = runArchive(enterpriseId, HycBizType.WAREHOUSE,
                    () -> masterDataSyncService.syncWarehouses(enterpriseId, spec, mappingTable, since));
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.WAREHOUSE, startedAt);
            }
            summaries.put(HycBizType.WAREHOUSE.name(), summary);
        }
        if (shouldExecute(config, scope, HycSyncScope.CUSTOMER, config.getSyncCustomer())) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastCustomerSyncAt());
            HycSyncSummary summary = runArchive(enterpriseId, HycBizType.CUSTOMER,
                    () -> masterDataSyncService.syncCustomers(enterpriseId, spec, mappingTable, since));
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.CUSTOMER, startedAt);
            }
            summaries.put(HycBizType.CUSTOMER.name(), summary);
        }
        if (shouldExecute(config, scope, HycSyncScope.SALE_ORDER, config.getSyncSaleOrder())) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastOrderSyncAt());
            HycSyncSummary summary = saleOrderSyncService.syncSaleOrders(enterpriseId, spec, mappingTable, since, fullSync);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.SALE_ORDER, startedAt);
            }
            summaries.put(HycBizType.SALE_ORDER.name(), summary);
        }
        if (shouldExecute(config, scope, HycSyncScope.SALE_OUTBOUND, config.getSyncSaleOutbound())) {
            requireOutboundStart(config, spec);
            Date startedAt = new Date();
            HycSyncSummary summary = outboundWritebackService.syncOutboundWritebacks(
                    enterpriseId, spec, mappingTable, config.getOutboundEnabledFrom());
            if (summary.failed() == 0 && summary.verifyRequired() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.SALE_OUTBOUND, startedAt);
            }
            summaries.put(HycBizType.SALE_OUTBOUND.name(), summary);
        }

        int totalSynced = 0;
        int totalSkipped = 0;
        int totalFailed = 0;
        int totalVerifyRequired = 0;
        Map<String, Map<String, Object>> details = new LinkedHashMap<>();
        for (Map.Entry<String, HycSyncSummary> entry : summaries.entrySet()) {
            HycSyncSummary s = entry.getValue();
            totalSynced += s.synced();
            totalSkipped += s.skipped();
            totalFailed += s.failed();
            totalVerifyRequired += s.verifyRequired();
            details.put(entry.getKey(), s.toMap());
        }
        results.put("synced", totalSynced);
        results.put("skipped", totalSkipped);
        results.put("failed", totalFailed);
        results.put("verifyRequired", totalVerifyRequired);
        results.put("details", details);
        return results;
    }

    private HycSyncSummary runArchive(int enterpriseId, HycBizType type, java.util.function.Supplier<HycSyncSummary> job) {
        try {
            return job.get();
        } catch (HycBoundaryException | HycSyncException ex) {
            String code = ex instanceof HycBoundaryException b ? b.getCode() : ((HycSyncException) ex).getCode();
            auditService.recordLog(enterpriseId, type, HycSyncDirection.HYC_TO_LANS, null,
                    HycSyncStatus.FAILED, 0, null, null, code, 0L);
            return HycSyncSummary.empty().plusFailed();
        }
    }

    /**
     * Single-record retry: each domain asks Chanjet for that one record through the official
     * precise filter ({@code code} / {@code voucherCode}) instead of scanning every page.
     */
    public Map<String, Object> retry(int enterpriseId, Long logId, String rawBizType, String rawExternalKey) {
        HycBizType bizType;
        String externalKey;
        if (logId != null) {
            HycSyncLog log = auditService.findLogById(enterpriseId, logId)
                    .orElseThrow(() -> new HycSyncException("LOG_NOT_FOUND", "Sync log not found: id=" + logId));
            bizType = HycBizType.parse(log.getSyncType());
            externalKey = log.getBizKey();
            if (externalKey == null || externalKey.isBlank()) {
                throw new HycBoundaryException("INVALID_RETRY", "Retry the domain for a page-level error");
            }
        } else {
            bizType = HycBizType.parse(rawBizType);
            if (rawExternalKey == null || rawExternalKey.isBlank()) {
                throw new HycBoundaryException("INVALID_RETRY", "externalKey is required when logId is absent");
            }
            externalKey = rawExternalKey.trim();
        }

        // Same switch gate as trigger(): enforced before any credential is
        // decrypted and before HYC is contacted, for both the logId and the
        // explicit bizType+externalKey forms.
        HycSyncConfig config = configService.requireConfigEntity(enterpriseId);
        requireGlobalSwitch(config);
        requireDomainSwitch(config, bizType);

        HycConnectionSpec spec = configService.toConnectionSpec(config);
        HycMappingTable mappingTable = configService.loadMappingTable(enterpriseId);

        boolean ok;
        String status;
        switch (bizType) {
            case GOODS -> {
                HycGoodsRecord rec = masterDataSyncService.fetchGoodsByCode(spec, externalKey);
                ok = masterDataSyncService.syncSingleGoods(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case SUPPLIER -> {
                HycSupplierRecord rec = masterDataSyncService.fetchSupplierByCode(spec, externalKey);
                ok = masterDataSyncService.syncSingleSupplier(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case WAREHOUSE -> {
                HycWarehouseRecord rec = masterDataSyncService.fetchWarehouseByCode(spec, externalKey);
                ok = masterDataSyncService.syncSingleWarehouse(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case CUSTOMER -> {
                HycCustomerRecord rec = masterDataSyncService.fetchCustomerByCode(spec, externalKey);
                ok = masterDataSyncService.syncSingleCustomer(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case SALE_ORDER -> {
                HycSaleOrderRecord rec = saleOrderSyncService.fetchSaleOrderByCode(spec, externalKey);
                // An explicit retry is a user request to refresh this order:
                // unlocked orders are rewritten even when the payload is unchanged.
                HycSyncStatus result = saleOrderSyncService.syncSingleSaleOrder(enterpriseId, spec, rec, mappingTable, true);
                ok = result == HycSyncStatus.SUCCESS;
                status = result.name();
            }
            case SALE_OUTBOUND -> {
                if (spec.adapterMode() == HycAdapterMode.REAL) {
                    requireOutboundStart(config, spec);
                }
                HycSyncStatus result = outboundWritebackService.retrySingleOutbound(enterpriseId, spec, mappingTable, externalKey, config.getOutboundEnabledFrom());
                ok = result == HycSyncStatus.SUCCESS;
                status = result.name();
            }
            default -> throw new HycSyncException("UNSUPPORTED_BIZ_TYPE", "Unsupported bizType: " + bizType);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("ok", ok);
        out.put("bizType", bizType.name());
        out.put("externalKey", externalKey);
        out.put("status", status);
        return out;
    }

    /** Global switch, shared by trigger() and retry(). */
    private void requireGlobalSwitch(HycSyncConfig config) {
        if (!Boolean.TRUE.equals(config.getEnabled())) {
            throw new HycSyncException(
                    "SYNC_DISABLED",
                    "HYC sync is disabled for enterpriseId=" + config.getEnterpriseId()
            );
        }
    }

    /**
     * Real write-backs need an explicit start instant: without it nothing is pushed, so that
     * enabling Chanjet auth can never start pushing historical outbound bills.
     */
    private void requireOutboundStart(HycSyncConfig config, HycConnectionSpec spec) {
        if (spec.adapterMode() == HycAdapterMode.REAL && config.getOutboundEnabledFrom() == null) {
            throw new HycSyncException(
                    "OUTBOUND_START_NOT_SET",
                    "outboundEnabledFrom is not configured: real outbound write-back stays disabled to protect historical bills"
            );
        }
    }

    private boolean domainSwitchOf(HycSyncConfig config, HycSyncScope target) {
        return switch (target) {
            case GOODS -> Boolean.TRUE.equals(config.getSyncGoods());
            case SUPPLIER -> Boolean.TRUE.equals(config.getSyncSupplier());
            case WAREHOUSE -> Boolean.TRUE.equals(config.getSyncWarehouse());
            case CUSTOMER -> Boolean.TRUE.equals(config.getSyncCustomer());
            case SALE_ORDER -> Boolean.TRUE.equals(config.getSyncSaleOrder());
            case SALE_OUTBOUND -> Boolean.TRUE.equals(config.getSyncSaleOutbound());
            default -> true;
        };
    }

    /**
     * Per-domain switch for a retry. A retry always targets one business type,
     * so a disabled domain is rejected rather than silently skipped.
     */
    private void requireDomainSwitch(HycSyncConfig config, HycBizType bizType) {
        HycSyncScope target = HycSyncScope.valueOf(bizType.name());
        if (!domainSwitchOf(config, target)) {
            throw new HycSyncException(
                    "SYNC_SCOPE_DISABLED",
                    "HYC sync scope " + target.name() + " is disabled for enterpriseId=" + config.getEnterpriseId()
            );
        }
    }

    private boolean shouldRun(HycSyncScope requested, HycSyncScope target) {
        if (requested == HycSyncScope.ALL) {
            return true;
        }
        if (requested == HycSyncScope.MASTER) {
            return target == HycSyncScope.GOODS
                    || target == HycSyncScope.SUPPLIER
                    || target == HycSyncScope.WAREHOUSE
                    || target == HycSyncScope.CUSTOMER;
        }
        return requested == target;
    }

    /**
     * A domain runs only when the requested scope covers it AND its per-domain
     * switch is enabled. An explicitly requested single scope whose switch is
     * off is rejected instead of being silently skipped; ALL/MASTER just skip
     * the disabled domains.
     */
    private boolean shouldExecute(HycSyncConfig config, HycSyncScope scope, HycSyncScope target, Boolean domainSwitch) {
        if (!shouldRun(scope, target)) {
            return false;
        }
        if (Boolean.TRUE.equals(domainSwitch)) {
            return true;
        }
        if (scope == target) {
            throw new HycSyncException(
                    "SYNC_SCOPE_DISABLED",
                    "HYC sync scope " + target.name() + " is disabled for enterpriseId=" + config.getEnterpriseId()
            );
        }
        return false;
    }

    private String formatSince(Date lastSyncAt) {
        if (lastSyncAt == null) {
            return null;
        }
        return HYC_TS_FORMAT.format(lastSyncAt.toInstant());
    }
}
