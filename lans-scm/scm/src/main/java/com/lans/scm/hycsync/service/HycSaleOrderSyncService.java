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
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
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
        List<HycSaleOrderRecord> records = masterDataSyncService.fetchAllPages(
                spec, modifiedSince, HycMasterDataSyncService.PAGE_SIZE_ORDER, clientRouter.route(spec.adapterMode())::fetchSaleOrders);
        HycSyncSummary summary = HycSyncSummary.empty();
        for (HycSaleOrderRecord record : records) {
            HycSyncStatus status = syncSingleSaleOrder(enterpriseId, spec, record, table, fullSync);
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
        return syncSingleSaleOrder(enterpriseId, null, record, table, false);
    }

    /** Single-order retry lookup: one page filtered by the official {@code voucherCode}. */
    public HycSaleOrderRecord fetchSaleOrderByCode(HycConnectionSpec spec, String voucherCode) {
        HycPage<HycSaleOrderRecord> page = clientRouter.route(spec.adapterMode())
                .fetchSaleOrders(spec, HycPageRequest.of(1, HycMasterDataSyncService.PAGE_SIZE_ORDER, null, voucherCode));
        return page.list().stream().filter(r -> voucherCode.equals(r.orderCode())).findFirst()
                .orElseThrow(() -> new HycSyncException("HYC_RECORD_NOT_FOUND", "Sale order not found in HYC: " + voucherCode));
    }

    /**
     * @param spec          connection used to fetch the official {@code orderItems[].id}; when
     *                      {@code null} (pure mapping tests) the list rows are used as they are
     * @param forceRefresh  when true, an existing unlocked order is rewritten even if its
     *                      effective content hash is unchanged (explicit full sync or manual retry)
     */
    public HycSyncStatus syncSingleSaleOrder(
            int enterpriseId, HycConnectionSpec spec, HycSaleOrderRecord record, HycMappingTable table,
            boolean forceRefresh
    ) {
        long start = System.currentTimeMillis();
        String key = record.orderCode();
        HycSaleOrderRecord enriched = HycDomainMapper.isSaleOrderEligible(record, table)
                ? enrichWithDetailIds(spec, record) : record;
        String hash = auditService.payloadHash(enriched);

        if (!HycDomainMapper.isSaleOrderEligible(enriched, table)) {
            boolean previouslyImported = auditService.findIdempotency(enterpriseId, HycBizType.SALE_ORDER, key)
                    .map(HycSyncIdempotency::getLansId).isPresent();
            HycSyncStatus status = previouslyImported ? HycSyncStatus.FAILED : HycSyncStatus.SKIPPED;
            String reason = (previouslyImported ? "ORDER_REVIEW_REQUIRED: " : "ORDER_STATUS_NOT_ELIGIBLE: ")
                    + enriched.orderStatus();
            auditService.upsertIdempotency(
                    enterpriseId, HycBizType.SALE_ORDER, key,
                    null, key, hash,
                    status, reason, false
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                    status, 0, enriched, null, reason, System.currentTimeMillis() - start
            );
            return status;
        }

        try {
            java.util.Set<String> ids = new java.util.HashSet<>();
            for (var detail : enriched.details()) {
                if (detail.hycOrderDetailId() != null && !ids.add(detail.hycOrderDetailId())) {
                    throw new HycSyncException("DUPLICATE_SOURCE_LINE", "Duplicate source sales order detail id");
                }
            }
            if (ids.size() < enriched.details().size() && enriched.details().stream()
                    .map(HycSaleOrderDetailRecord::inventoryCode).distinct().count() < enriched.details().size()) {
                throw new HycSyncException("AMBIGUOUS_SOURCE_LINES", "Repeated products require verified source detail ids");
            }
            Customer customer = customerService.getOne(new LambdaQueryWrapper<Customer>()
                    .eq(Customer::getEnterpriseId, enterpriseId)
                    .eq(Customer::getHycCode, enriched.customerCode())
                    .last("LIMIT 1"), false);
            if (customer == null) {
                throw new HycSyncException("MISSING_CUSTOMER", "Customer not found for hycCode=" + enriched.customerCode());
            }
            if (enriched.warehouseCode() == null || enriched.warehouseCode().isBlank()
                    || enriched.details().stream().anyMatch(d -> d.warehouseCode() != null
                    && !d.warehouseCode().equals(enriched.warehouseCode()))) {
                throw new HycSyncException("AMBIGUOUS_ORDER_WAREHOUSE",
                        "Order " + key + " has no header warehouse and its lines span several warehouses");
            }
            Inventory warehouse = inventoryService.getOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getEnterpriseId, enterpriseId)
                    .eq(Inventory::getHycCode, enriched.warehouseCode())
                    .last("LIMIT 1"), false);
            if (warehouse == null) {
                throw new HycSyncException("MISSING_WAREHOUSE", "Warehouse not found for hycCode=" + enriched.warehouseCode());
            }

            Map<String, GoodsRef> goodsByCode = new LinkedHashMap<>();
            for (HycSaleOrderDetailRecord detail : enriched.details()) {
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

            MappedSaleOrder mapped = HycDomainMapper.mapSaleOrder(enriched, customerRef, warehouseRef, goodsByCode, table);
            HycSaleOrderPersistenceService.PersistOutcome outcome =
                    persistenceService.upsertOrderAndItems(enterpriseId, mapped, hash, forceRefresh,
                            spec == null ? null : spec.adapterMode().name() + ":" + spec.bookId());
            if (outcome.status() == HycSyncStatus.SKIPPED) {
                auditService.recordLog(
                        enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                        HycSyncStatus.SKIPPED, 0, enriched, null, outcome.reason(), System.currentTimeMillis() - start
                );
                return HycSyncStatus.SKIPPED;
            }
            OrdersSale saved = outcome.order();
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_ORDER, HycSyncDirection.HYC_TO_LANS, key,
                    HycSyncStatus.SUCCESS, 0, enriched, Map.of("orderId", saved.getId(), "code", saved.getCode()),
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
                    HycSyncStatus.FAILED, failed.getRetryCount(), enriched, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return HycSyncStatus.FAILED;
        }
    }

    /**
     * Fills {@code hycOrderDetailId} from the official detail query, matching detail items to
     * list rows by product, quantity, amount, unit and warehouse (the same product may appear on several lines). When the
     * detail call is unavailable the order is still imported without line identities; the outbound
     * write-back then omits {@code refVoucherDetailId} (optional in the official contract).
     */
    HycSaleOrderRecord enrichWithDetailIds(HycConnectionSpec spec, HycSaleOrderRecord record) {
        if (spec == null || record.details().stream().allMatch(d -> d.hycOrderDetailId() != null)) {
            return record;
        }
        List<HycSaleOrderDetailRecord> detailItems;
        try {
            detailItems = clientRouter.route(spec.adapterMode()).fetchSaleOrderDetail(spec, record.orderId());
        } catch (RuntimeException ex) {
            log.warn("Sale order detail unavailable for {} ({}); importing without line identities",
                    record.orderCode(), ex instanceof HycSyncException s ? s.getCode() : ex.getClass().getSimpleName());
            return record;
        }
        if (detailItems == null || detailItems.isEmpty()) {
            return record;
        }
        if (detailItems.size() != record.details().size()) {
            log.warn("Sale order {} detail has {} lines while the list has {}; line identities may be partial",
                    record.orderCode(), detailItems.size(), record.details().size());
        }
        java.util.ArrayDeque<HycSaleOrderDetailRecord> pool = new java.util.ArrayDeque<>(detailItems);
        List<HycSaleOrderDetailRecord> out = new java.util.ArrayList<>(record.details().size());
        for (HycSaleOrderDetailRecord line : record.details()) {
            HycSaleOrderDetailRecord match = null;
            for (java.util.Iterator<HycSaleOrderDetailRecord> it = pool.iterator(); it.hasNext(); ) {
                HycSaleOrderDetailRecord candidate = it.next();
                if (line.inventoryCode().equals(candidate.inventoryCode())
                        && line.quantity().compareTo(candidate.quantity()) == 0
                        && line.amount().compareTo(candidate.amount()) == 0
                        && line.unitPrice().compareTo(candidate.unitPrice()) == 0
                        && (candidate.unitName() == null || candidate.unitName().equals(line.unitName()))
                        && (candidate.warehouseCode() == null || candidate.warehouseCode().equals(line.warehouseCode()))) {
                    match = candidate;
                    it.remove();
                    break;
                }
            }
            out.add(match == null ? line : line.withHycOrderDetailId(match.hycOrderDetailId()));
        }
        return record.withDetails(out);
    }
}
