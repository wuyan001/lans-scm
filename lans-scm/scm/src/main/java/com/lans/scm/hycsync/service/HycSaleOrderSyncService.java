package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapping.MappedModels.*;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import com.lans.scm.service.*;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HycSaleOrderSyncService {
    private final HycClientRouter clientRouter;
    private final HycMasterDataSyncService masterDataSyncService;
    private final HycSaleOrderPersistenceService persistenceService;
    private final HycSyncAuditService auditService;
    private final CustomerService customerService;
    private final InventoryService inventoryService;
    private final GoodsService goodsService;

    public HycSaleOrderSyncService(
            HycClientRouter clientRouter,
            HycMasterDataSyncService masterDataSyncService,
            HycSaleOrderPersistenceService persistenceService,
            HycSyncAuditService auditService,
            CustomerService customerService,
            InventoryService inventoryService,
            GoodsService goodsService
    ) {
        this.clientRouter = clientRouter;
        this.masterDataSyncService = masterDataSyncService;
        this.persistenceService = persistenceService;
        this.auditService = auditService;
        this.customerService = customerService;
        this.inventoryService = inventoryService;
        this.goodsService = goodsService;
    }

    public HycSyncSummary syncSaleOrders(int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String modifiedSince) {
        return syncSaleOrders(enterpriseId, spec, table, modifiedSince, false);
    }

    public HycSyncSummary syncSaleOrders(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String modifiedSince, boolean fullSync
    ) {
        HycClient client = clientRouter.route(spec.adapterMode());
        List<HycSaleOrderRecord> records = masterDataSyncService.fetchAllPages(spec, modifiedSince, client::fetchSaleOrders);
        HycSyncSummary summary = HycSyncSummary.empty();
        for (HycSaleOrderRecord record : records) {
            HycSyncStatus status = syncSingleSaleOrder(enterpriseId, record, table, fullSync);
            if (status == HycSyncStatus.SUCCESS) {
                summary = summary.plusSynced();
            } else if (status == HycSyncStatus.SKIPPED) {
                summary = summary.plusSkipped();
            } else {
                summary = summary.plusFailed();
            }
        }
        return summary;
    }

    public HycSyncStatus syncSingleSaleOrder(int enterpriseId, HycSaleOrderRecord record, HycMappingTable table) {
        return syncSingleSaleOrder(enterpriseId, record, table, false);
    }

    /**
     * @param forceRefresh when true, an existing unlocked order is rewritten
     *                     even if its effective content hash is unchanged
     *                     (explicit full sync or manual retry)
     */
    public HycSyncStatus syncSingleSaleOrder(
            int enterpriseId, HycSaleOrderRecord record, HycMappingTable table, boolean forceRefresh
    ) {
        long start = System.currentTimeMillis();
        String key = record.orderCode();
        String hash = auditService.payloadHash(record);

        if (!HycDomainMapper.isSaleOrderEligible(record, table)) {
            String reason = "ORDER_STATUS_NOT_ELIGIBLE: " + record.orderStatus();
            auditService.upsertIdempotency(
                    enterpriseId, HycBizType.SALE_ORDER, key,
                    null, key, hash,
                    HycSyncStatus.SKIPPED, reason, false
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SKIPPED, 0, record, null, reason, System.currentTimeMillis() - start
            );
            return HycSyncStatus.SKIPPED;
        }

        try {
            Customer customer = customerService.getOne(new LambdaQueryWrapper<Customer>()
                    .eq(Customer::getEnterpriseId, enterpriseId)
                    .eq(Customer::getHycCode, record.customerCode())
                    .last("LIMIT 1"), false);
            if (customer == null) {
                throw new HycSyncException("MISSING_CUSTOMER", "Customer not found for hycCode=" + record.customerCode());
            }

            Inventory warehouse = inventoryService.getOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getEnterpriseId, enterpriseId)
                    .eq(Inventory::getHycCode, record.warehouseCode())
                    .last("LIMIT 1"), false);
            if (warehouse == null) {
                throw new HycSyncException("MISSING_WAREHOUSE", "Warehouse not found for hycCode=" + record.warehouseCode());
            }

            Map<String, GoodsRef> goodsByCode = new LinkedHashMap<>();
            for (HycSaleOrderDetailRecord detail : record.details()) {
                if (goodsByCode.containsKey(detail.inventoryCode())) {
                    continue;
                }
                Goods goods = goodsService.getOne(new LambdaQueryWrapper<Goods>()
                        .eq(Goods::getEnterpriseId, enterpriseId)
                        .eq(Goods::getHycCode, detail.inventoryCode())
                        .last("LIMIT 1"), false);
                if (goods == null) {
                    throw new HycSyncException("MISSING_GOODS", "Goods not found for hycCode=" + detail.inventoryCode());
                }
                goodsByCode.put(detail.inventoryCode(), new GoodsRef(
                        goods.getId(),
                        goods.getCode(),
                        goods.getName(),
                        goods.getSpec(),
                        goods.getMaterialTypes(),
                        goods.getSaleType() != null ? goods.getSaleType() : 1,
                        goods.isSn(),
                        goods.getPid()
                ));
            }

            CustomerRef customerRef = new CustomerRef(
                    customer.getId(),
                    customer.getCode(),
                    customer.getName(),
                    customer.getCustTypeId(),
                    customer.getLinkman(),
                    customer.getMobile(),
                    customer.getAddress()
            );
            WarehouseRef warehouseRef = new WarehouseRef(
                    warehouse.getId(),
                    warehouse.getCode(),
                    warehouse.getInventoryName(),
                    warehouse.getDeptId()
            );

            MappedSaleOrder mapped = HycDomainMapper.mapSaleOrder(record, customerRef, warehouseRef, goodsByCode, table);
            HycSaleOrderPersistenceService.PersistOutcome outcome =
                    persistenceService.upsertOrderAndItems(enterpriseId, mapped, hash, forceRefresh);
            if (outcome.status() == HycSyncStatus.SKIPPED) {
                auditService.recordLog(
                        enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                        HycSyncStatus.SKIPPED, 0, record, null, outcome.reason(), System.currentTimeMillis() - start
                );
                return HycSyncStatus.SKIPPED;
            }
            OrdersSale saved = outcome.order();
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SUCCESS, 0, record, Map.of("orderId", saved.getId(), "code", saved.getCode()),
                    outcome.reason(), System.currentTimeMillis() - start
            );
            return HycSyncStatus.SUCCESS;
        } catch (RuntimeException ex) {
            HycSyncIdempotency failed = auditService.upsertIdempotency(
                    enterpriseId, HycBizType.SALE_ORDER, key,
                    null, key, hash,
                    HycSyncStatus.FAILED, ex.getMessage(), true
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.FAILED, failed.getRetryCount(), record, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return HycSyncStatus.FAILED;
        }
    }
}
