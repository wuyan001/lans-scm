package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapping.MappedModels.OutboundHeaderRef;
import com.lans.scm.hycsync.mapping.MappedModels.OutboundLineRef;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import com.lans.scm.service.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class HycOutboundWritebackService {
    private static final ZoneId ZONE_CN = ZoneId.of("Asia/Shanghai");

    private final HycClientRouter clientRouter;
    private final HycSyncAuditService auditService;
    private final OrdersSaleService ordersSaleService;
    private final OrdersSaleOutinvService ordersSaleOutinvService;
    private final OrderItemSaleinvoutService orderItemSaleinvoutService;
    private final CustomerService customerService;
    private final GoodsService goodsService;
    private final InventoryService inventoryService;

    public HycOutboundWritebackService(
            HycClientRouter clientRouter,
            HycSyncAuditService auditService,
            OrdersSaleService ordersSaleService,
            OrdersSaleOutinvService ordersSaleOutinvService,
            OrderItemSaleinvoutService orderItemSaleinvoutService,
            CustomerService customerService,
            GoodsService goodsService,
            InventoryService inventoryService
    ) {
        this.clientRouter = clientRouter;
        this.auditService = auditService;
        this.ordersSaleService = ordersSaleService;
        this.ordersSaleOutinvService = ordersSaleOutinvService;
        this.orderItemSaleinvoutService = orderItemSaleinvoutService;
        this.customerService = customerService;
        this.goodsService = goodsService;
        this.inventoryService = inventoryService;
    }

    public HycSyncSummary syncOutboundWritebacks(int enterpriseId, HycConnectionSpec spec, HycMappingTable table) {
        List<OrdersSale> syncOrders = ordersSaleService.list(new LambdaQueryWrapper<OrdersSale>()
                .eq(OrdersSale::getEnterpriseId, enterpriseId)
                .eq(OrdersSale::getOrderSource, HycDomainMapper.ORDER_SOURCE_CHANJET_SYNC));
        if (syncOrders.isEmpty()) {
            return HycSyncSummary.empty();
        }
        Map<Long, OrdersSale> orderById = syncOrders.stream()
                .collect(Collectors.toMap(OrdersSale::getId, o -> o, (a, b) -> a));

        List<OrdersSaleOutinv> outbounds = ordersSaleOutinvService.list(new LambdaQueryWrapper<OrdersSaleOutinv>()
                .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                .in(OrdersSaleOutinv::getOrderSaleId, orderById.keySet())
                .orderByAsc(OrdersSaleOutinv::getId));
        if (outbounds.isEmpty()) {
            return HycSyncSummary.empty();
        }

        Set<String> succeededCodes = auditService
                .listIdempotencyByStatus(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncStatus.SUCCESS)
                .stream()
                .map(HycSyncIdempotency::getExternalKey)
                .collect(Collectors.toSet());

        HycSyncSummary summary = HycSyncSummary.empty();
        for (OrdersSaleOutinv outinv : outbounds) {
            if (succeededCodes.contains(outinv.getCode())) {
                summary = summary.plusSkipped();
                continue;
            }
            OrdersSale parentOrder = orderById.get(outinv.getOrderSaleId());
            HycSyncStatus status = pushSingleOutbound(enterpriseId, spec, table, outinv, parentOrder);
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

    public HycSyncStatus retrySingleOutbound(int enterpriseId, HycConnectionSpec spec, HycMappingTable table, String outboundCode) {
        OrdersSaleOutinv outinv = ordersSaleOutinvService.getOne(new LambdaQueryWrapper<OrdersSaleOutinv>()
                .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                .eq(OrdersSaleOutinv::getCode, outboundCode)
                .last("LIMIT 1"), false);
        if (outinv == null) {
            throw new HycSyncException("OUTBOUND_NOT_FOUND", "Sales outbound not found for code=" + outboundCode);
        }
        OrdersSale parentOrder = ordersSaleService.getById(outinv.getOrderSaleId());
        if (parentOrder == null || !Integer.valueOf(enterpriseId).equals(parentOrder.getEnterpriseId())
                || !HycDomainMapper.ORDER_SOURCE_CHANJET_SYNC.equals(parentOrder.getOrderSource())) {
            throw new HycSyncException("OUTBOUND_NOT_HYC_ORDER", "Outbound does not belong to a CHANJET_SYNC sales order: " + outboundCode);
        }
        return pushSingleOutbound(enterpriseId, spec, table, outinv, parentOrder);
    }

    private HycSyncStatus pushSingleOutbound(
            int enterpriseId,
            HycConnectionSpec spec,
            HycMappingTable table,
            OrdersSaleOutinv outinv,
            OrdersSale parentOrder
    ) {
        long start = System.currentTimeMillis();
        String outboundCode = outinv.getCode();
        Optional<String> claim = auditService.tryClaimOutbound(enterpriseId, outboundCode, outinv.getId());
        if (claim.isEmpty()) {
            return HycSyncStatus.SKIPPED;
        }
        String claimToken = claim.get();
        HycSaleOutboundPushRequest pushRequest = null;
        HycSaleOutboundAck ack;
        String hash;
        try {
            pushRequest = buildPushRequest(enterpriseId, spec.bookId(), outinv, parentOrder, table);
            hash = auditService.payloadHash(pushRequest);
            HycClient client = clientRouter.route(spec.adapterMode());
            ack = client.pushSaleOutbound(spec, pushRequest);
        } catch (RuntimeException ex) {
            String errHash = pushRequest != null ? auditService.payloadHash(pushRequest) : null;
            int retryCount = auditService.failOutboundClaim(
                    enterpriseId, outboundCode, claimToken, outinv.getId(), errHash, ex.getMessage()
            );
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncDirection.LANS_TO_HYC, outboundCode,
                    HycSyncStatus.FAILED, retryCount, pushRequest, null, ex.getMessage(),
                    System.currentTimeMillis() - start
            );
            return HycSyncStatus.FAILED;
        }

        auditService.completeOutboundClaim(
                enterpriseId, outboundCode, claimToken, outinv.getId(), ack.hycBillNo(), hash
        );
        try {
            auditService.recordLog(
                    enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncDirection.LANS_TO_HYC, outboundCode,
                    HycSyncStatus.SUCCESS, 0, pushRequest, ack, null, System.currentTimeMillis() - start
            );
        } catch (RuntimeException logEx) {
            log.warn("Outbound write-back succeeded for code={} (hycBillNo={}) but audit log insert failed: {}",
                    outboundCode, ack.hycBillNo(), logEx.getMessage());
        }
        return HycSyncStatus.SUCCESS;
    }

    private HycSaleOutboundPushRequest buildPushRequest(
            int enterpriseId,
            String bookId,
            OrdersSaleOutinv outinv,
            OrdersSale parentOrder,
            HycMappingTable table
    ) {
        Customer customer = customerService.getById(parentOrder.getCustomerId());
        if (customer == null || !Integer.valueOf(enterpriseId).equals(customer.getEnterpriseId())
                || customer.getCode() == null || customer.getCode().isBlank()) {
            throw new HycSyncException("MISSING_CUSTOMER_CODE", "Customer code missing for customerId=" + parentOrder.getCustomerId());
        }

        List<OrderItemSaleOut> itemOuts = orderItemSaleinvoutService.list(new LambdaQueryWrapper<OrderItemSaleOut>()
                .eq(OrderItemSaleOut::getOrderId, outinv.getId())
                .orderByAsc(OrderItemSaleOut::getId));
        if (itemOuts.isEmpty()) {
            throw new HycSyncException("EMPTY_OUTBOUND_ITEMS", "No outbound detail lines for code=" + outinv.getCode());
        }

        List<OutboundLineRef> lines = new ArrayList<>(itemOuts.size());
        for (OrderItemSaleOut item : itemOuts) {
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null || goods.getEnterpriseId() != enterpriseId
                    || goods.getCode() == null || goods.getCode().isBlank()) {
                throw new HycSyncException("MISSING_GOODS_CODE", "Goods code missing for goodsId=" + item.getGoodsId());
            }
            String warehouseCode = resolveWarehouseCode(enterpriseId, item.getInventoryId());
            BigDecimal qty = item.getInvOutCount() != null ? item.getInvOutCount() : BigDecimal.ZERO;
            BigDecimal price = item.getPrice() != null ? item.getPrice() : BigDecimal.ZERO;
            BigDecimal amount = item.getSum() != null ? item.getSum() : price.multiply(qty);
            lines.add(new OutboundLineRef(
                    goods.getCode(),
                    warehouseCode,
                    item.getGoodsUnit() != null ? item.getGoodsUnit() : "",
                    qty,
                    price,
                    amount
            ));
        }

        LocalDate billDate = toLocalDate(outinv.getDbilldate() != null ? outinv.getDbilldate() : outinv.getCreateTime());
        OutboundHeaderRef header = new OutboundHeaderRef(
                outinv.getCode(),
                parentOrder.getCode(),
                parentOrder.getHycOrderId(),
                parentOrder.getHycOrderCode(),
                customer.getCode(),
                billDate
        );
        return HycDomainMapper.buildOutboundPushRequest(bookId, header, lines, table);
    }

    private String resolveWarehouseCode(int enterpriseId, Integer inventoryId) {
        if (inventoryId != null) {
            Inventory inv = inventoryService.getById(inventoryId);
            if (inv != null && Integer.valueOf(enterpriseId).equals(inv.getEnterpriseId())
                    && inv.getCode() != null && !inv.getCode().isBlank()) {
                return inv.getCode();
            }
        }
        throw new HycSyncException("MISSING_WAREHOUSE_CODE", "Warehouse code missing for inventoryId=" + inventoryId);
    }

    private LocalDate toLocalDate(Date date) {
        if (date == null) {
            return LocalDate.now(ZONE_CN);
        }
        return date.toInstant().atZone(ZONE_CN).toLocalDate();
    }
}
