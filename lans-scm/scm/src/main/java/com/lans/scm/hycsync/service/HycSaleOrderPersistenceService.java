package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.bean.OrdersSaleOutinv;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.MappedModels.MappedSaleOrder;
import com.lans.scm.hycsync.mapping.MappedModels.MappedSaleOrderItem;
import com.lans.scm.hycsync.model.HycBizType;
import com.lans.scm.hycsync.model.HycSyncStatus;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.InventoryService;
import com.lans.scm.service.OrderItemSaleService;
import com.lans.scm.service.OrdersSaleOutinvService;
import com.lans.scm.service.OrdersSaleService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Service
public class HycSaleOrderPersistenceService {
    private static final ZoneId ZONE_CN = ZoneId.of("Asia/Shanghai");

    private final OrdersSaleService ordersSaleService;
    private final OrderItemSaleService orderItemSaleService;
    private final HycSyncAuditService auditService;
    private final OrdersSaleOutinvService ordersSaleOutinvService;
    private final InventoryService inventoryService;
    private final DeptService deptService;

    public record PersistOutcome(HycSyncStatus status, OrdersSale order, String reason) {
    }

    public HycSaleOrderPersistenceService(
            OrdersSaleService ordersSaleService,
            OrderItemSaleService orderItemSaleService,
            HycSyncAuditService auditService,
            OrdersSaleOutinvService ordersSaleOutinvService,
            InventoryService inventoryService,
            DeptService deptService
    ) {
        this.ordersSaleService = ordersSaleService;
        this.orderItemSaleService = orderItemSaleService;
        this.auditService = auditService;
        this.ordersSaleOutinvService = ordersSaleOutinvService;
        this.inventoryService = inventoryService;
        this.deptService = deptService;
    }

    /**
     * Bumped whenever mapping or persistence semantics change. It is part of the
     * effective content hash, so orders imported by an older revision are
     * refreshed by the next sync even when the upstream payload did not change.
     */
    static final int MAPPING_REVISION = 3;

    private record OrderFingerprint(
            int mappingRevision,
            String payloadHash,
            Integer mdId,
            String mdName,
            MappedSaleOrder mapped
    ) {
    }

    public PersistOutcome upsertOrderAndItems(
            int enterpriseId,
            MappedSaleOrder mapped,
            String payloadHash
    ) {
        return upsertOrderAndItems(enterpriseId, mapped, payloadHash, false);
    }

    /**
     * @param forceRefresh when true, an existing unlocked order is rewritten
     *                     even when its effective content hash is unchanged
     */
    @Transactional(rollbackFor = Exception.class)
    public PersistOutcome upsertOrderAndItems(
            int enterpriseId,
            MappedSaleOrder mapped,
            String payloadHash,
            boolean forceRefresh
    ) {
        return upsertOrderAndItems(enterpriseId, mapped, payloadHash, forceRefresh, null);
    }

    @Transactional(rollbackFor = Exception.class)
    public PersistOutcome upsertOrderAndItems(int enterpriseId, MappedSaleOrder mapped,
                                              String payloadHash, boolean forceRefresh, String source) {
        OrdersSale existing = lockExistingOrder(enterpriseId, mapped.hycOrderCode());
        List<OrderItemSale> lockedExistingItems = List.of();
        if (existing != null) {
            lockedExistingItems = orderItemSaleService.list(new LambdaQueryWrapper<OrderItemSale>()
                    .eq(OrderItemSale::getOrderId, existing.getId())
                    .orderByAsc(OrderItemSale::getId)
                    .last("FOR UPDATE"));
            // The downstream lock is checked before anything else: a locked
            // order is never rewritten, whatever changed upstream or in the mapping.
            if (isDownstreamLocked(existing, lockedExistingItems)) {
                return new PersistOutcome(
                        HycSyncStatus.SKIPPED,
                        existing,
                        "DOWNSTREAM_LOCKED: orderId=" + existing.getId()
                );
            }
        }

        if (lockedExistingItems.stream().anyMatch(item -> item.getHycOrderDetailId() != null)
                && mapped.items().stream().anyMatch(line -> line.hycOrderDetailId() == null)) {
            throw new HycSyncException("ORDER_DETAIL_UNAVAILABLE", "Cannot discard existing source line identities");
        }
        // The department is resolved (and validated) before the unchanged check
        // so that it is part of the effective content hash.
        DeptRef deptRef = resolveDeptRef(enterpriseId, mapped.warehouseId());
        // The hash covers the effective mapped result and the resolved
        // department, not only the raw upstream payload: a mapping correction,
        // a warehouse/department change or a mapper revision refreshes the
        // order even when HYC returns the same record.
        String effectiveHash = payloadHash == null ? null
                : auditService.payloadHash(new OrderFingerprint(
                        MAPPING_REVISION, payloadHash, deptRef.deptId(), deptRef.deptName(), mapped));

        if (existing != null && !forceRefresh) {
            HycSyncIdempotency existingIdem = auditService
                    .findIdempotency(enterpriseId, HycBizType.SALE_ORDER, mapped.hycOrderCode())
                    .orElse(null);
            if (existingIdem != null
                    && HycSyncStatus.SUCCESS.name().equals(existingIdem.getStatus())
                    && effectiveHash != null
                    && java.util.Objects.equals(source, existingIdem.getRequestPayload())
                    && effectiveHash.equals(existingIdem.getPayloadHash())) {
                return new PersistOutcome(HycSyncStatus.SUCCESS, existing, "UNCHANGED");
            }
        }

        OrdersSale order = existing != null ? existing : new OrdersSale();
        order.setEnterpriseId(enterpriseId);
        order.setOrderSource(mapped.orderSource());
        order.setHycOrderId(mapped.hycOrderId());
        order.setHycOrderCode(mapped.hycOrderCode());
        order.setCode(mapped.code());
        order.setCustomerId(mapped.customerId());
        order.setCustomerName(mapped.customerName());
        order.setSettleCustomerId(mapped.settleCustomerId());
        order.setSettleCustomerName(mapped.settleCustomerName());
        order.setCustTypeId(mapped.custTypeId());
        order.setLinkman(mapped.linkman());
        order.setLinkphone(mapped.linkphone());
        order.setCustomerAddress(mapped.customerAddress());
        order.setDeliveryDate(toDate(mapped.deliveryDate()));
        order.setPs(mapped.ps());
        order.setMaterialTypes(mapped.materialTypes());
        order.setCount(mapped.count());
        order.setCountBcp(mapped.countBcp());
        order.setCountGift(mapped.countGift());
        order.setCountTotal(mapped.countTotal());
        order.setSum(mapped.sum());
        order.setExecuteState(mapped.executeState());
        order.setAllToChuku(mapped.allToChuku());
        if (order.getReturnCount() == null) {
            order.setReturnCount(BigDecimal.ZERO);
        }

        order.setMdId(deptRef.deptId());
        order.setMdName(deptRef.deptName());
        Date orderDate = toOrderDateTimestamp(mapped.orderDate());

        if (existing == null) {
            ordersSaleService.save(order);
            // MyBatisPlugsFieldConfig.insertFill unconditionally overwrites createTime with
            // new Date() on insert, so the real orderDate must be written back explicitly.
            if (mapped.orderDate() != null) {
                ordersSaleService.update(new LambdaUpdateWrapper<OrdersSale>()
                        .eq(OrdersSale::getId, order.getId())
                        .eq(OrdersSale::getEnterpriseId, enterpriseId)
                        .set(OrdersSale::getCreateTime, orderDate));
            }
            List<OrderItemSale> toInsert = new ArrayList<>(mapped.items().size());
            for (MappedSaleOrderItem line : mapped.items()) {
                toInsert.add(populateItem(new OrderItemSale(), order.getId(), enterpriseId, mapped, line, deptRef.deptId()));
            }
            orderItemSaleService.saveBatch(toInsert);
            if (orderDate != null) {
                order.setCreateTime(orderDate);
            }
        } else {
            ordersSaleService.updateById(order);
            // updateById skips null fields, so upstream-cleared deliveryDate/ps would keep
            // their old values in the database; write them explicitly instead.
            LambdaUpdateWrapper<OrdersSale> headUpdate = new LambdaUpdateWrapper<OrdersSale>()
                    .eq(OrdersSale::getId, order.getId())
                    .eq(OrdersSale::getEnterpriseId, enterpriseId)
                    .set(OrdersSale::getDeliveryDate, toDate(mapped.deliveryDate()))
                    .set(OrdersSale::getPs, mapped.ps())
                    .set(OrdersSale::getMdId, deptRef.deptId())
                    .set(OrdersSale::getMdName, deptRef.deptName());
            if (mapped.orderDate() != null) {
                headUpdate.set(OrdersSale::getCreateTime, orderDate);
            }
            ordersSaleService.update(headUpdate);
            if (orderDate != null) {
                order.setCreateTime(orderDate);
            }
            syncItemsInPlace(order.getId(), enterpriseId, mapped, lockedExistingItems, deptRef.deptId());
        }

        auditService.upsertIdempotency(
                enterpriseId, HycBizType.SALE_ORDER, mapped.hycOrderCode(),
                order.getId(), mapped.hycOrderCode(), effectiveHash,
                HycSyncStatus.SUCCESS, null, false, source
        );
        return new PersistOutcome(HycSyncStatus.SUCCESS, order, null);
    }

    private record DeptRef(Integer deptId, String deptName) {
    }

    /**
     * Resolves the department of the order's warehouse. The department must
     * exist, belong to the same tenant as the order and not be deleted; anything
     * else is rejected before the order is persisted, so an order can never
     * reference another tenant's organization or keep a dangling department.
     */
    private DeptRef resolveDeptRef(int enterpriseId, Integer warehouseId) {
        if (warehouseId == null) {
            return new DeptRef(null, null);
        }
        Inventory warehouse = inventoryService.getById(warehouseId);
        if (warehouse == null || !Integer.valueOf(enterpriseId).equals(warehouse.getEnterpriseId())) {
            throw new HycSyncException(
                    "INVALID_WAREHOUSE_DEPT",
                    "Warehouse not found for warehouseId=" + warehouseId + " in enterpriseId=" + enterpriseId
            );
        }
        Integer deptId = warehouse.getDeptId();
        if (deptId == null || deptId <= 0) {
            throw new HycSyncException(
                    "INVALID_WAREHOUSE_DEPT",
                    "Warehouse id=" + warehouseId + " has no department (deptId=" + deptId + ")"
            );
        }
        Dept dept = deptService.getById(deptId);
        if (dept == null || !Integer.valueOf(enterpriseId).equals(dept.getEnterpriseId()) || dept.getDeleteStatus() != 0) {
            throw new HycSyncException(
                    "INVALID_WAREHOUSE_DEPT",
                    "Warehouse id=" + warehouseId + " references deptId=" + deptId
                            + " which is missing, deleted, or belongs to another tenant (enterpriseId=" + enterpriseId + ")"
            );
        }
        return new DeptRef(deptId, dept.getDeptName());
    }

    private void syncItemsInPlace(
            Long orderId,
            int enterpriseId,
            MappedSaleOrder mapped,
            List<OrderItemSale> existingItems,
            Integer deptId
    ) {
        List<OrderItemSale> remaining = new ArrayList<>(existingItems);
        List<OrderItemSale> toUpdate = new ArrayList<>();
        List<OrderItemSale> toInsert = new ArrayList<>();
        List<OrderItemSale> matchedItems = new ArrayList<>();
        List<MappedSaleOrderItem> matchedLines = new ArrayList<>();

        // Pass 1: the Chanjet line identity decides. Two lines of the same product (different
        // price/lot/origin) keep their own LANS rows across re-syncs.
        List<MappedSaleOrderItem> unmatchedLines = new ArrayList<>();
        for (MappedSaleOrderItem line : mapped.items()) {
            OrderItemSale matched = null;
            if (line.hycOrderDetailId() != null) {
                for (int i = 0; i < remaining.size(); i++) {
                    OrderItemSale candidate = remaining.get(i);
                    if (line.hycOrderDetailId().equals(candidate.getHycOrderDetailId())) {
                        matched = remaining.remove(i);
                        break;
                    }
                }
            }
            if (matched != null) {
                populateItem(matched, orderId, enterpriseId, mapped, line, deptId);
                toUpdate.add(matched);
                matchedItems.add(matched);
                matchedLines.add(line);
            } else {
                unmatchedLines.add(line);
            }
        }
        // Pass 2: lines without a known identity (or whose row vanished) fall back to the goods id.
        for (MappedSaleOrderItem line : unmatchedLines) {
            OrderItemSale matched = null;
            for (int i = 0; i < remaining.size(); i++) {
                if (remaining.get(i).getHycOrderDetailId() == null
                        && line.goodsId().equals(remaining.get(i).getGoodsId())) {
                    matched = remaining.remove(i);
                    break;
                }
            }
            if (matched != null) {
                populateItem(matched, orderId, enterpriseId, mapped, line, deptId);
                toUpdate.add(matched);
                matchedItems.add(matched);
                matchedLines.add(line);
            } else {
                toInsert.add(populateItem(new OrderItemSale(), orderId, enterpriseId, mapped, line, deptId));
            }
        }
        if (!toUpdate.isEmpty()) {
            orderItemSaleService.updateBatchById(toUpdate);
            // updateById/updateBatchById skip null fields, so an upstream-cleared
            // value (deliveryDate, purchaseState, processState) would keep its
            // old value; write those nullable fields explicitly, null included.
            for (int i = 0; i < matchedItems.size(); i++) {
                MappedSaleOrderItem line = matchedLines.get(i);
                orderItemSaleService.update(new LambdaUpdateWrapper<OrderItemSale>()
                        .eq(OrderItemSale::getId, matchedItems.get(i).getId())
                        .eq(OrderItemSale::getOrderId, orderId)
                        .set(OrderItemSale::getDeliveryDate, toDate(line.deliveryDate()))
                        .set(OrderItemSale::getPurchaseState, line.purchaseState())
                        .set(OrderItemSale::getProcessState, line.processState())
                        .set(OrderItemSale::getHycOrderDetailId, line.hycOrderDetailId()));
            }
        }
        if (!toInsert.isEmpty()) {
            orderItemSaleService.saveBatch(toInsert);
        }
        if (!remaining.isEmpty()) {
            List<Long> obsoleteIds = remaining.stream().map(OrderItemSale::getId).toList();
            orderItemSaleService.removeByIds(obsoleteIds);
        }
    }

    private OrderItemSale populateItem(
            OrderItemSale item,
            Long orderId,
            int enterpriseId,
            MappedSaleOrder mapped,
            MappedSaleOrderItem line,
            Integer deptId
    ) {
        item.setOrderId(orderId);
        item.setEnterpriseId(enterpriseId);
        item.setGoodsId(line.goodsId());
        item.setGoodsName(line.goodsName());
        item.setGoodsSpec(line.goodsSpec());
        item.setGoodsUnit(line.goodsUnit());
        item.setMaterialTypes(line.materialTypes());
        item.setSaleType(line.saleType());
        item.setSn(line.sn());
        item.setOrderCount(line.orderCount());
        item.setPrice(line.price());
        item.setItemSum(line.itemSum());
        item.setCustomerId(mapped.customerId());
        item.setCustomerName(mapped.customerName());
        item.setSettleCustomerId(mapped.settleCustomerId());
        item.setSettleCustomerName(mapped.settleCustomerName());
        item.setCustTypeId(mapped.custTypeId());
        item.setDeliveryDate(toDate(line.deliveryDate()));
        item.setPurchaseState(line.purchaseState());
        item.setProcessState(line.processState());
        item.setOutInvTotalCount(line.outInvTotalCount());
        item.setOutInvClosed(line.outInvClosed());
        item.setMdId(deptId);
        item.setHycOrderDetailId(line.hycOrderDetailId());
        if (item.getReturnCount() == null) {
            item.setReturnCount(BigDecimal.ZERO);
        }
        return item;
    }

    private OrdersSale lockExistingOrder(int enterpriseId, String hycOrderCode) {
        return ordersSaleService.getOne(new LambdaQueryWrapper<OrdersSale>()
                .eq(OrdersSale::getEnterpriseId, enterpriseId)
                .eq(OrdersSale::getHycOrderCode, hycOrderCode)
                .last("LIMIT 1 FOR UPDATE"), false);
    }

    private boolean isDownstreamLocked(OrdersSale order, List<OrderItemSale> items) {
        if (order.getSaleMrpId() != null) {
            return true;
        }
        if (order.getExecuteState() != null && order.getExecuteState() != OrderExecuteState.NOT) {
            return true;
        }
        if (order.isAllToChuku()) {
            return true;
        }
        for (OrderItemSale item : items) {
            if (item.getPtId() != null || item.getPurchaseItemId() != null || item.isOutInvClosed()) {
                return true;
            }
            if (item.getOutInvTotalCount() != null && item.getOutInvTotalCount().compareTo(BigDecimal.ZERO) > 0) {
                return true;
            }
            if (item.getInventoryZyIds() != null && !item.getInventoryZyIds().isBlank()) {
                // Inventory pre-allocation is held on the line, so its ID must not be reused.
                return true;
            }
        }
        long outinvCount = ordersSaleOutinvService.count(new LambdaQueryWrapper<OrdersSaleOutinv>()
                .eq(OrdersSaleOutinv::getEnterpriseId, order.getEnterpriseId())
                .eq(OrdersSaleOutinv::getOrderSaleId, order.getId()));
        if (outinvCount > 0) {
            // An outbound bill already exists, even when outInvTotalCount is still zero.
            return true;
        }
        return false;
    }

    private Date toDate(LocalDate localDate) {
        if (localDate == null) {
            return null;
        }
        return Date.from(localDate.atStartOfDay(ZONE_CN).toInstant());
    }

    /**
     * Timestamp stored in {@code orders_sale.createTime} for an imported order
     * date. The existing LANS sales list queries a closed interval
     * {@code [startDate, endDate + 1 day]} on createTime, so an order placed at
     * 00:00:00 would leak into the previous day's list. Noon (Asia/Shanghai)
     * keeps the order inside its own calendar day for that interval while still
     * reporting the correct order date.
     */
    private Date toOrderDateTimestamp(LocalDate orderDate) {
        if (orderDate == null) {
            return null;
        }
        return Date.from(orderDate.atTime(12, 0).atZone(ZONE_CN).toInstant());
    }
}
