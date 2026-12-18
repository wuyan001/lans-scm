package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.mapping.MappedModels.MappedSaleOrder;
import com.lans.scm.hycsync.mapping.MappedModels.MappedSaleOrderItem;
import com.lans.scm.hycsync.model.HycBizType;
import com.lans.scm.hycsync.model.HycSyncStatus;
import com.lans.scm.service.OrderItemSaleService;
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

    public record PersistOutcome(HycSyncStatus status, OrdersSale order, String reason) {
    }

    public HycSaleOrderPersistenceService(
            OrdersSaleService ordersSaleService,
            OrderItemSaleService orderItemSaleService,
            HycSyncAuditService auditService
    ) {
        this.ordersSaleService = ordersSaleService;
        this.orderItemSaleService = orderItemSaleService;
        this.auditService = auditService;
    }

    @Transactional(rollbackFor = Exception.class)
    public PersistOutcome upsertOrderAndItems(
            int enterpriseId,
            MappedSaleOrder mapped,
            String payloadHash
    ) {
        OrdersSale existing = lockExistingOrder(enterpriseId, mapped.hycOrderCode());
        List<OrderItemSale> lockedExistingItems = List.of();
        if (existing != null) {
            lockedExistingItems = orderItemSaleService.list(new LambdaQueryWrapper<OrderItemSale>()
                    .eq(OrderItemSale::getOrderId, existing.getId())
                    .orderByAsc(OrderItemSale::getId)
                    .last("FOR UPDATE"));
            if (isDownstreamLocked(existing, lockedExistingItems)) {
                return new PersistOutcome(
                        HycSyncStatus.SKIPPED,
                        existing,
                        "DOWNSTREAM_LOCKED: orderId=" + existing.getId()
                );
            }
            HycSyncIdempotency existingIdem = auditService
                    .findIdempotency(enterpriseId, HycBizType.SALE_ORDER, mapped.hycOrderCode())
                    .orElse(null);
            if (existingIdem != null
                    && HycSyncStatus.SUCCESS.name().equals(existingIdem.getStatus())
                    && payloadHash != null
                    && payloadHash.equals(existingIdem.getPayloadHash())) {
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

        if (existing == null) {
            ordersSaleService.save(order);
            List<OrderItemSale> toInsert = new ArrayList<>(mapped.items().size());
            for (MappedSaleOrderItem line : mapped.items()) {
                toInsert.add(populateItem(new OrderItemSale(), order.getId(), enterpriseId, mapped, line));
            }
            orderItemSaleService.saveBatch(toInsert);
        } else {
            ordersSaleService.updateById(order);
            syncItemsInPlace(order.getId(), enterpriseId, mapped, lockedExistingItems);
        }

        auditService.upsertIdempotency(
                enterpriseId, HycBizType.SALE_ORDER, mapped.hycOrderCode(),
                order.getId(), mapped.hycOrderCode(), payloadHash,
                HycSyncStatus.SUCCESS, null, false
        );
        return new PersistOutcome(HycSyncStatus.SUCCESS, order, null);
    }

    private void syncItemsInPlace(
            Long orderId,
            int enterpriseId,
            MappedSaleOrder mapped,
            List<OrderItemSale> existingItems
    ) {
        List<OrderItemSale> remaining = new ArrayList<>(existingItems);
        List<OrderItemSale> toUpdate = new ArrayList<>();
        List<OrderItemSale> toInsert = new ArrayList<>();

        for (MappedSaleOrderItem line : mapped.items()) {
            OrderItemSale matched = null;
            for (int i = 0; i < remaining.size(); i++) {
                if (line.goodsId().equals(remaining.get(i).getGoodsId())) {
                    matched = remaining.remove(i);
                    break;
                }
            }
            if (matched != null) {
                populateItem(matched, orderId, enterpriseId, mapped, line);
                toUpdate.add(matched);
            } else {
                toInsert.add(populateItem(new OrderItemSale(), orderId, enterpriseId, mapped, line));
            }
        }
        if (!toUpdate.isEmpty()) {
            orderItemSaleService.updateBatchById(toUpdate);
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
            MappedSaleOrderItem line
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
        }
        return false;
    }

    private Date toDate(LocalDate localDate) {
        if (localDate == null) {
            return null;
        }
        return Date.from(localDate.atStartOfDay(ZONE_CN).toInstant());
    }
}
