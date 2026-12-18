package com.lans.scm.hycsync.service;

import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.entity.HycSyncLog;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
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
    private final HycClientRouter clientRouter;

    public HycSyncOrchestrator(
            HycConfigService configService,
            HycMasterDataSyncService masterDataSyncService,
            HycSaleOrderSyncService saleOrderSyncService,
            HycOutboundWritebackService outboundWritebackService,
            HycSyncAuditService auditService,
            HycClientRouter clientRouter
    ) {
        this.configService = configService;
        this.masterDataSyncService = masterDataSyncService;
        this.saleOrderSyncService = saleOrderSyncService;
        this.outboundWritebackService = outboundWritebackService;
        this.auditService = auditService;
        this.clientRouter = clientRouter;
    }

    public Map<String, Object> trigger(int enterpriseId, HycSyncScope scope, boolean fullSync) {
        HycSyncConfig config = configService.requireConfigEntity(enterpriseId);
        HycConnectionSpec spec = configService.toConnectionSpec(config);
        HycMappingTable mappingTable = configService.loadMappingTable(enterpriseId);

        Map<String, Object> results = new LinkedHashMap<>();
        results.put("scope", scope.name());
        results.put("fullSync", fullSync);
        Map<String, HycSyncSummary> summaries = new LinkedHashMap<>();

        if (shouldRun(scope, HycSyncScope.GOODS) && (scope == HycSyncScope.GOODS || Boolean.TRUE.equals(config.getSyncGoods()))) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastGoodsSyncAt());
            HycSyncSummary summary = masterDataSyncService.syncGoods(enterpriseId, spec, mappingTable, since);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.GOODS, startedAt);
            }
            summaries.put(HycBizType.GOODS.name(), summary);
        }
        if (shouldRun(scope, HycSyncScope.SUPPLIER) && (scope == HycSyncScope.SUPPLIER || Boolean.TRUE.equals(config.getSyncSupplier()))) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastSupplierSyncAt());
            HycSyncSummary summary = masterDataSyncService.syncSuppliers(enterpriseId, spec, mappingTable, since);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.SUPPLIER, startedAt);
            }
            summaries.put(HycBizType.SUPPLIER.name(), summary);
        }
        if (shouldRun(scope, HycSyncScope.WAREHOUSE) && (scope == HycSyncScope.WAREHOUSE || Boolean.TRUE.equals(config.getSyncWarehouse()))) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastWarehouseSyncAt());
            HycSyncSummary summary = masterDataSyncService.syncWarehouses(enterpriseId, spec, mappingTable, since);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.WAREHOUSE, startedAt);
            }
            summaries.put(HycBizType.WAREHOUSE.name(), summary);
        }
        if (shouldRun(scope, HycSyncScope.CUSTOMER) && (scope == HycSyncScope.CUSTOMER || Boolean.TRUE.equals(config.getSyncCustomer()))) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastCustomerSyncAt());
            HycSyncSummary summary = masterDataSyncService.syncCustomers(enterpriseId, spec, mappingTable, since);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.CUSTOMER, startedAt);
            }
            summaries.put(HycBizType.CUSTOMER.name(), summary);
        }
        if (shouldRun(scope, HycSyncScope.SALE_ORDER) && (scope == HycSyncScope.SALE_ORDER || Boolean.TRUE.equals(config.getSyncSaleOrder()))) {
            Date startedAt = new Date();
            String since = fullSync ? null : formatSince(config.getLastOrderSyncAt());
            HycSyncSummary summary = saleOrderSyncService.syncSaleOrders(enterpriseId, spec, mappingTable, since);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.SALE_ORDER, startedAt);
            }
            summaries.put(HycBizType.SALE_ORDER.name(), summary);
        }
        if (shouldRun(scope, HycSyncScope.SALE_OUTBOUND) && (scope == HycSyncScope.SALE_OUTBOUND || Boolean.TRUE.equals(config.getSyncSaleOutbound()))) {
            Date startedAt = new Date();
            HycSyncSummary summary = outboundWritebackService.syncOutboundWritebacks(enterpriseId, spec, mappingTable);
            if (summary.failed() == 0) {
                configService.touchLastSyncAt(enterpriseId, HycBizType.SALE_OUTBOUND, startedAt);
            }
            summaries.put(HycBizType.SALE_OUTBOUND.name(), summary);
        }

        int totalSynced = 0;
        int totalSkipped = 0;
        int totalFailed = 0;
        Map<String, Map<String, Object>> details = new LinkedHashMap<>();
        for (Map.Entry<String, HycSyncSummary> entry : summaries.entrySet()) {
            HycSyncSummary s = entry.getValue();
            totalSynced += s.synced();
            totalSkipped += s.skipped();
            totalFailed += s.failed();
            details.put(entry.getKey(), s.toMap());
        }
        results.put("synced", totalSynced);
        results.put("skipped", totalSkipped);
        results.put("failed", totalFailed);
        results.put("details", details);
        return results;
    }

    public Map<String, Object> retry(int enterpriseId, Long logId, String rawBizType, String rawExternalKey) {
        HycBizType bizType;
        String externalKey;
        if (logId != null) {
            HycSyncLog log = auditService.findLogById(enterpriseId, logId)
                    .orElseThrow(() -> new HycSyncException("LOG_NOT_FOUND", "Sync log not found: id=" + logId));
            bizType = HycBizType.parse(log.getSyncType());
            externalKey = log.getBizKey();
        } else {
            bizType = HycBizType.parse(rawBizType);
            if (rawExternalKey == null || rawExternalKey.isBlank()) {
                throw new HycBoundaryException("INVALID_RETRY", "externalKey is required when logId is absent");
            }
            externalKey = rawExternalKey.trim();
        }

        HycSyncConfig config = configService.requireConfigEntity(enterpriseId);
        HycConnectionSpec spec = configService.toConnectionSpec(config);
        HycMappingTable mappingTable = configService.loadMappingTable(enterpriseId);
        HycClient client = clientRouter.route(spec.adapterMode());

        boolean ok;
        String status;
        switch (bizType) {
            case GOODS -> {
                HycGoodsRecord rec = masterDataSyncService.fetchAllPages(spec, null, client::fetchGoods).stream()
                        .filter(r -> externalKey.equals(r.inventoryCode()))
                        .findFirst()
                        .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Goods not found in HYC: " + externalKey));
                ok = masterDataSyncService.syncSingleGoods(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case SUPPLIER -> {
                HycSupplierRecord rec = masterDataSyncService.fetchAllPages(spec, null, client::fetchSuppliers).stream()
                        .filter(r -> externalKey.equals(r.supplierCode()))
                        .findFirst()
                        .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Supplier not found in HYC: " + externalKey));
                ok = masterDataSyncService.syncSingleSupplier(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case WAREHOUSE -> {
                HycWarehouseRecord rec = masterDataSyncService.fetchAllPages(spec, null, client::fetchWarehouses).stream()
                        .filter(r -> externalKey.equals(r.warehouseCode()))
                        .findFirst()
                        .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Warehouse not found in HYC: " + externalKey));
                ok = masterDataSyncService.syncSingleWarehouse(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case CUSTOMER -> {
                HycCustomerRecord rec = masterDataSyncService.fetchAllPages(spec, null, client::fetchCustomers).stream()
                        .filter(r -> externalKey.equals(r.customerCode()))
                        .findFirst()
                        .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Customer not found in HYC: " + externalKey));
                ok = masterDataSyncService.syncSingleCustomer(enterpriseId, rec, mappingTable);
                status = ok ? HycSyncStatus.SUCCESS.name() : HycSyncStatus.FAILED.name();
            }
            case SALE_ORDER -> {
                HycSaleOrderRecord rec = masterDataSyncService.fetchAllPages(spec, null, client::fetchSaleOrders).stream()
                        .filter(r -> externalKey.equals(r.orderCode()))
                        .findFirst()
                        .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Sale order not found in HYC: " + externalKey));
                HycSyncStatus result = saleOrderSyncService.syncSingleSaleOrder(enterpriseId, rec, mappingTable);
                ok = result == HycSyncStatus.SUCCESS;
                status = result.name();
            }
            case SALE_OUTBOUND -> {
                HycSyncStatus result = outboundWritebackService.retrySingleOutbound(enterpriseId, spec, mappingTable, externalKey);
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

    private String formatSince(Date lastSyncAt) {
        if (lastSyncAt == null) {
            return null;
        }
        return HYC_TS_FORMAT.format(lastSyncAt.toInstant());
    }
}
