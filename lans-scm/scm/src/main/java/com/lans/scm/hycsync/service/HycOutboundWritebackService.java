package com.lans.scm.hycsync.service;

import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.bean.*;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.hycsync.adapter.ChanjetSalesStockoutBuilder;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.exception.HycOutboundRejectedException;
import com.lans.scm.hycsync.exception.HycOutboundUncertainException;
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

/**
 * LANS sales outbound → Chanjet {@code salesstockout/add} with the write-once state machine.
 * <pre>
 * claim (PROCESSING) → pre-check + build → freeze official JSON → SENDING → one HTTP attempt
 *     ├─ data.id                       → SUCCESS
 *     ├─ explicit rejection / pre-check → FAILED (retryable after a controlled fix)
 *     └─ 5xx, 408, timeout, unreadable → VERIFY_REQUIRED (never re-sent automatically or directly)
 * </pre>
 * Pre-checks: HYC-synced source order with its HYC order id, outbound in execution state,
 * non-empty lines, single warehouse, tenant-scoped HYC codes, strict reverse unit mapping,
 * serial numbers for SN goods, lot-controlled goods rejected (LANS lines carry no lot).
 */
@Slf4j
@Service
public class HycOutboundWritebackService {
    private static final ZoneId ZONE_CN = ZoneId.of("Asia/Shanghai");

    private final HycClientRouter clientRouter;
    private final HycSyncAuditService auditService;
    private final OrdersSaleService ordersSaleService;
    private final OrdersSaleOutinvService ordersSaleOutinvService;
    private final OrderItemSaleinvoutService orderItemSaleinvoutService;
    private final OrderItemSaleService orderItemSaleService;
    private final CustomerService customerService;
    private final GoodsService goodsService;
    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;

    public HycOutboundWritebackService(
            HycClientRouter clientRouter,
            HycSyncAuditService auditService,
            OrdersSaleService ordersSaleService,
            OrdersSaleOutinvService ordersSaleOutinvService,
            OrderItemSaleinvoutService orderItemSaleinvoutService,
            OrderItemSaleService orderItemSaleService,
            CustomerService customerService,
            GoodsService goodsService,
            InventoryService inventoryService,
            ObjectMapper objectMapper
    ) {
        this.clientRouter = clientRouter;
        this.auditService = auditService;
        this.ordersSaleService = ordersSaleService;
        this.ordersSaleOutinvService = ordersSaleOutinvService;
        this.orderItemSaleinvoutService = orderItemSaleinvoutService;
        this.orderItemSaleService = orderItemSaleService;
        this.customerService = customerService;
        this.goodsService = goodsService;
        this.inventoryService = inventoryService;
        this.objectMapper = objectMapper;
    }

    /**
     * @param outboundEnabledFrom bills dated before this instant are not pushed (REAL only; a FAKE
     *                            drill never reaches Chanjet). {@code null} pushes nothing in REAL mode.
     */
    public HycSyncSummary syncOutboundWritebacks(int enterpriseId, HycConnectionSpec spec, HycMappingTable table,
                                                 Date outboundEnabledFrom) {
        int recovered = auditService.recoverStaleSending(enterpriseId);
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
        Set<String> inFlightOrDone = new HashSet<>();
        for (HycSyncStatus st : List.of(HycSyncStatus.SUCCESS, HycSyncStatus.SENDING, HycSyncStatus.VERIFY_REQUIRED)) {
            auditService.listIdempotencyByStatus(enterpriseId, HycBizType.SALE_OUTBOUND, st)
                    .forEach(row -> inFlightOrDone.add(row.getExternalKey()));
        }

        HycSyncSummary summary = HycSyncSummary.empty();
        if (recovered > 0) {
            summary = new HycSyncSummary(0, 0, 0, recovered);
        }
        for (OrdersSaleOutinv outinv : outbounds) {
            String key = HycSyncAuditService.outboundIdempotencyKey(spec.adapterMode(), outinv.getCode());
            if (inFlightOrDone.contains(key)) {
                summary = summary.plusSkipped();
                continue;
            }
            if (spec.adapterMode() == HycAdapterMode.REAL && !withinWindow(outinv, outboundEnabledFrom)) {
                summary = summary.plusSkipped();
                continue;
            }
            OrdersSale parentOrder = orderById.get(outinv.getOrderSaleId());
            HycSyncStatus status = pushSingleOutbound(enterpriseId, spec, table, outinv, parentOrder);
            summary = switch (status) {
                case SUCCESS -> summary.plusSynced();
                case VERIFY_REQUIRED -> summary.plusVerifyRequired();
                case SKIPPED -> summary.plusSkipped();
                default -> summary.plusFailed();
            };
        }
        return summary;
    }

    /** Manual retry: blocked for VERIFY_REQUIRED (use the verification endpoint) and SENDING. */
    public HycSyncStatus retrySingleOutbound(int enterpriseId, HycConnectionSpec spec, HycMappingTable table,
                                             String outboundCode, Date outboundEnabledFrom) {
        OrdersSaleOutinv outinv = ordersSaleOutinvService.getOne(new LambdaQueryWrapper<OrdersSaleOutinv>()
                .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                .eq(OrdersSaleOutinv::getCode, outboundCode)
                .last("LIMIT 1"), false);
        if (outinv == null) {
            throw new HycSyncException("OUTBOUND_NOT_FOUND", "Sales outbound not found for code=" + outboundCode);
        }
        if (spec.adapterMode() == HycAdapterMode.REAL && !withinWindow(outinv, outboundEnabledFrom)) {
            throw new HycSyncException("OUTBOUND_BEFORE_START", "Outbound predates write-back activation");
        }
        OrdersSale parentOrder = ordersSaleService.getById(outinv.getOrderSaleId());
        if (parentOrder == null || !Integer.valueOf(enterpriseId).equals(parentOrder.getEnterpriseId())
                || !HycDomainMapper.ORDER_SOURCE_CHANJET_SYNC.equals(parentOrder.getOrderSource())) {
            throw new HycSyncException("OUTBOUND_NOT_HYC_ORDER",
                    "Outbound does not belong to a CHANJET_SYNC sales order: " + outboundCode);
        }
        String key = HycSyncAuditService.outboundIdempotencyKey(spec.adapterMode(), outboundCode);
        HycSyncIdempotency row = auditService.findIdempotency(enterpriseId, HycBizType.SALE_OUTBOUND, key).orElse(null);
        if (row != null) {
            if (HycSyncStatus.VERIFY_REQUIRED.name().equals(row.getStatus())) {
                throw new HycSyncException("OUTBOUND_VERIFY_REQUIRED",
                        "Outbound " + outboundCode + " is VERIFY_REQUIRED: the Chanjet outcome is unknown. "
                                + "Run POST /hyc/outbound/verify (CHECK → CONFIRM_*) instead of retrying.");
            }
            if (HycSyncStatus.SENDING.name().equals(row.getStatus())) {
                throw new HycSyncException("OUTBOUND_IN_PROGRESS",
                        "Outbound " + outboundCode + " is being sent by another worker");
            }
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
        String idempotencyKey = HycSyncAuditService.outboundIdempotencyKey(spec.adapterMode(), outboundCode);
        Optional<String> claim = auditService.tryClaimOutbound(enterpriseId, idempotencyKey, outinv.getId());
        if (claim.isEmpty()) {
            return HycSyncStatus.SKIPPED;
        }
        String claimToken = claim.get();
        HycSaleOutboundPushRequest pushRequest;
        String frozenJson;
        String hash;
        try {
            if (spec.adapterMode() == HycAdapterMode.REAL
                    && !("REAL:" + spec.bookId()).equals(auditService.lastRequestPayload(
                            enterpriseId, HycBizType.SALE_ORDER, parentOrder.getHycOrderCode()))) {
                throw new HycSyncException("OUTBOUND_SOURCE_MISMATCH", "Verify the source order in the current REAL book");
            }
            pushRequest = buildPushRequest(enterpriseId, spec.bookId(), outinv, parentOrder, table);
            frozenJson = ChanjetSalesStockoutBuilder.toWireJson(objectMapper, pushRequest);
            hash = auditService.payloadHash(frozenJson);
        } catch (RuntimeException ex) {
            HycSyncAuditService.FailClaimOutcome failed = auditService.failOutboundClaim(
                    enterpriseId, idempotencyKey, claimToken, outinv.getId(), null, ex.getMessage());
            if (!failed.owned()) {
                log.warn("Outbound claim lost for code={} while failing; another worker took over", outboundCode);
                return HycSyncStatus.SKIPPED;
            }
            auditService.recordLog(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncDirection.LANS_TO_HYC, outboundCode,
                    HycSyncStatus.FAILED, failed.retryCount(), null, null, ex.getMessage(),
                    System.currentTimeMillis() - start);
            return HycSyncStatus.FAILED;
        }

        if (!auditService.markSending(enterpriseId, idempotencyKey, claimToken, frozenJson, hash, spec.bookId())) {
            log.warn("Outbound claim lost for code={} before sending; another worker took over", outboundCode);
            return HycSyncStatus.SKIPPED;
        }

        HycClient client = clientRouter.route(spec.adapterMode());
        HycSaleOutboundAck ack;
        try {
            ack = client.pushSaleOutbound(spec, pushRequest);
        } catch (HycOutboundRejectedException ex) {
            return failAfterSend(enterpriseId, idempotencyKey, claimToken, outinv, hash, ex.getMessage(), start);
        } catch (RuntimeException ex) {
            // The frozen request has left the process: anything other than an explicit rejection
            // (5xx, timeout, unreadable reply, missing id) leaves the outcome unknown.
            boolean lost = !auditService.markVerifyRequired(enterpriseId, idempotencyKey, claimToken,
                    outinv.getId(), hash, reason(ex));
            if (lost) {
                log.warn("Outbound claim lost for code={} after an uncertain send; another worker took over", outboundCode);
                return HycSyncStatus.SKIPPED;
            }
            auditService.recordLog(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncDirection.LANS_TO_HYC, outboundCode,
                    HycSyncStatus.VERIFY_REQUIRED, 0, pushRequest, null, reason(ex),
                    System.currentTimeMillis() - start);
            log.warn("Outbound {} outcome unknown ({}); moved to VERIFY_REQUIRED, it will not be re-sent automatically",
                    outboundCode, ex instanceof HycSyncException s ? s.getCode() : ex.getClass().getSimpleName());
            return HycSyncStatus.VERIFY_REQUIRED;
        }

        if (!auditService.completeOutboundClaim(enterpriseId, idempotencyKey, claimToken, outinv.getId(),
                ack.hycBillId(), ack.hycBillNo(), hash)) {
            log.warn("Outbound claim lost for code={} (hycBillId={}); another worker took over", outboundCode,
                    ack.hycBillId());
            return HycSyncStatus.SKIPPED;
        }
        try {
            auditService.recordLog(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncDirection.LANS_TO_HYC, outboundCode,
                    HycSyncStatus.SUCCESS, 0, pushRequest, ack, null, System.currentTimeMillis() - start);
        } catch (RuntimeException logEx) {
            log.warn("Outbound write-back succeeded for code={} (hycBillId={}) but audit log insert failed: {}",
                    outboundCode, ack.hycBillId(), logEx.getMessage());
        }
        return HycSyncStatus.SUCCESS;
    }

    private HycSyncStatus failAfterSend(int enterpriseId, String idempotencyKey, String claimToken,
                                        OrdersSaleOutinv outinv, String hash, String error, long start) {
        HycSyncAuditService.FailClaimOutcome failed = auditService.failOutboundClaim(
                enterpriseId, idempotencyKey, claimToken, outinv.getId(), hash, error);
        if (!failed.owned()) {
            return HycSyncStatus.SKIPPED;
        }
        auditService.recordLog(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncDirection.LANS_TO_HYC, outinv.getCode(),
                HycSyncStatus.FAILED, failed.retryCount(), null, null, error, System.currentTimeMillis() - start);
        return HycSyncStatus.FAILED;
    }

    private static String reason(RuntimeException ex) {
        if (ex instanceof HycOutboundUncertainException u) {
            return u.getMessage();
        }
        if (ex instanceof HycSyncException s) {
            return "OUTCOME_UNKNOWN: " + s.getCode() + ": " + s.getMessage();
        }
        return "OUTCOME_UNKNOWN: " + ex.getClass().getSimpleName();
    }

    static boolean withinWindow(OrdersSaleOutinv outinv, Date from) {
        if (from == null) {
            return false;
        }
        Date billDate = outinv.getDbilldate() != null ? outinv.getDbilldate() : outinv.getCreateTime();
        return billDate != null && !billDate.before(from);
    }

    private HycSaleOutboundPushRequest buildPushRequest(
            int enterpriseId,
            String bookId,
            OrdersSaleOutinv outinv,
            OrdersSale parentOrder,
            HycMappingTable table
    ) {
        if (parentOrder.getHycOrderId() == null || parentOrder.getHycOrderId().isBlank()) {
            throw new HycSyncException("MISSING_HYC_ORDER",
                    "Parent sales order carries no Chanjet order id (code=" + parentOrder.getCode() + ")");
        }
        if (parentOrder.getExecuteState() == null || parentOrder.getExecuteState() != OrderExecuteState.executed || !parentOrder.isAllToChuku()) {
            throw new HycSyncException("OUTBOUND_NOT_EXECUTING",
                    "Sales order is not fully shipped (executeState=" + parentOrder.getExecuteState()
                            + "); outbound " + outinv.getCode() + " is not write-back eligible");
        }

        if (auditService.findIdempotency(enterpriseId, HycBizType.SALE_ORDER, parentOrder.getHycOrderCode())
                .filter(row -> HycSyncStatus.FAILED.name().equals(row.getStatus())).isPresent()) {
            throw new HycSyncException("ORDER_REVIEW_REQUIRED", "Resolve the upstream order conflict first");
        }
        Customer customer = customerService.getById(parentOrder.getCustomerId());
        if (customer == null || !Integer.valueOf(enterpriseId).equals(customer.getEnterpriseId())
                || !hasHycCode(customer.getHycCode())) {
            throw new HycSyncException("MISSING_CUSTOMER_HYC_CODE",
                    "Customer HYC code missing for customerId=" + parentOrder.getCustomerId());
        }

        List<OrderItemSaleOut> itemOuts = orderItemSaleinvoutService.list(new LambdaQueryWrapper<OrderItemSaleOut>()
                .eq(OrderItemSaleOut::getOrderId, outinv.getId())
                .orderByAsc(OrderItemSaleOut::getId));
        if (itemOuts.isEmpty()) {
            throw new HycSyncException("EMPTY_OUTBOUND_ITEMS", "No outbound detail lines for code=" + outinv.getCode());
        }

        Set<String> warehouseCodes = new LinkedHashSet<>();
        List<OutboundLineRef> lines = new ArrayList<>(itemOuts.size());
        for (OrderItemSaleOut item : itemOuts) {
            BigDecimal qty = item.getInvOutCount() != null ? item.getInvOutCount() : BigDecimal.ZERO;
            if (qty.compareTo(BigDecimal.ZERO) <= 0) {
                throw new HycSyncException("EMPTY_OUTBOUND_LINE",
                        "Outbound line " + item.getId() + " of " + outinv.getCode() + " has no shipped quantity");
            }
            Goods goods = goodsService.getById(item.getGoodsId());
            if (goods == null || !Integer.valueOf(enterpriseId).equals(goods.getEnterpriseId())
                    || !hasHycCode(goods.getHycCode())) {
                throw new HycSyncException("MISSING_GOODS_HYC_CODE",
                        "Goods HYC code missing for goodsId=" + item.getGoodsId());
            }
            if (isLotControlled(enterpriseId, goods.getHycCode())) {
                throw new HycSyncException("LOT_CTRL_UNSUPPORTED",
                        "Goods " + goods.getHycCode() + " is lot-controlled in Chanjet but LANS outbound lines carry no lot number");
            }
            List<String> serialNos = new ArrayList<>();
            if (goods.isSn()) {
                serialNos.addAll(splitSerials(item.getSerialCodes()));
                if (qty.compareTo(BigDecimal.valueOf(serialNos.size())) != 0 || new HashSet<>(serialNos).size() != serialNos.size()) {
                    throw new HycSyncException("MISSING_SERIAL_NUMBERS",
                            "SN goods " + goods.getHycCode() + " has no serial numbers on outbound line " + item.getId());
                }
            }
            String warehouseCode = resolveWarehouseCode(enterpriseId, item.getInventoryId());
            warehouseCodes.add(warehouseCode);
            BigDecimal price = item.getPrice();
            if (price == null || price.signum() < 0 || !hasHycCode(item.getGoodsUnit()) || item.getSum() == null
                    || item.getSum().compareTo(price.multiply(qty).setScale(4, java.math.RoundingMode.HALF_UP)) != 0) {
                throw new HycSyncException("INVALID_OUTBOUND_AMOUNT", "Check transaction unit, price and amount");
            }
            BigDecimal amount = item.getSum();
            String refDetailId = resolveRefDetailId(enterpriseId, parentOrder.getId(), item);
            lines.add(new OutboundLineRef(
                    goods.getHycCode(),
                    warehouseCode,
                    item.getGoodsUnit() != null ? item.getGoodsUnit() : "",
                    qty,
                    price,
                    amount,
                    parseTaxRate(goods.getTaxrate()),
                    null,
                    serialNos,
                    refDetailId,
                    false
            ));
        }
        if (warehouseCodes.size() != 1) {
            throw new HycSyncException("MULTI_WAREHOUSE_UNSUPPORTED",
                    "Outbound " + outinv.getCode() + " spans several warehouses " + warehouseCodes
                            + "; Chanjet needs one header warehouse");
        }
        String warehouseCode = warehouseCodes.iterator().next();

        LocalDate billDate = toLocalDate(outinv.getDbilldate() != null ? outinv.getDbilldate() : outinv.getCreateTime());
        OutboundHeaderRef header = new OutboundHeaderRef(
                outinv.getCode(),
                parentOrder.getCode(),
                parentOrder.getHycOrderId(),
                parentOrder.getHycOrderCode(),
                customer.getHycCode(),
                customer.getHycCode(),
                warehouseCode,
                null,
                billDate,
                "LANS outbound " + outinv.getCode() + " / " + parentOrder.getCode()
        );
        return HycDomainMapper.buildOutboundPushRequest(bookId, header, lines, table);
    }

    private String resolveRefDetailId(int enterpriseId, Long orderId, OrderItemSaleOut item) {
        OrderItemSale line = item.getSaleItemId() == null ? null : orderItemSaleService.getById(item.getSaleItemId());
        if (line == null || !Integer.valueOf(enterpriseId).equals(line.getEnterpriseId())
                || !orderId.equals(line.getOrderId()) || !item.getGoodsId().equals(line.getGoodsId())
                || !hasHycCode(line.getHycOrderDetailId())) {
            throw new HycSyncException("MISSING_SOURCE_DETAIL", "Cannot identify the source sales order line");
        }
        return line.getHycOrderDetailId();
    }

    private boolean isLotControlled(int enterpriseId, String goodsHycCode) {
        String payload = auditService.lastRequestPayload(enterpriseId, HycBizType.GOODS, goodsHycCode);
        if (payload == null || payload.isBlank()) {
            throw new HycSyncException("LOT_STATUS_UNKNOWN", "Sync product lot control before writing back");
        }
        try {
            JsonNode node = objectMapper.readTree(payload);
            if (!node.path("lotCtrlEnabled").isBoolean()) throw new IllegalArgumentException();
            return node.path("lotCtrlEnabled").asBoolean(false);
        } catch (RuntimeException | java.io.IOException ex) {
            throw new HycSyncException("LOT_STATUS_UNKNOWN", "Refresh product lot control before writing back");
        }
    }

    private static BigDecimal parseTaxRate(String taxRate) {
        try {
            BigDecimal tax = new BigDecimal(taxRate == null ? "" : taxRate.trim());
            if (tax.signum() >= 0 && tax.compareTo(BigDecimal.valueOf(100)) <= 0) return tax;
        } catch (NumberFormatException ignored) {
            // Missing and malformed rates both require an explicit correction.
        }
        throw new HycSyncException("INVALID_TAX_RATE", "Missing or invalid product tax rate");
    }

    private static List<String> splitSerials(String serialCodes) {
        if (serialCodes == null || serialCodes.isBlank()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String s : serialCodes.split("[,;\\n]")) {
            String t = s.trim();
            if (!t.isEmpty()) {
                out.add(t);
            }
        }
        return out;
    }

    private static boolean hasHycCode(String hycCode) {
        return hycCode != null && !hycCode.isBlank();
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String resolveWarehouseCode(int enterpriseId, Integer inventoryId) {
        if (inventoryId != null) {
            Inventory inv = inventoryService.getById(inventoryId);
            if (inv != null && Integer.valueOf(enterpriseId).equals(inv.getEnterpriseId())
                    && hasHycCode(inv.getHycCode())) {
                return inv.getHycCode();
            }
        }
        throw new HycSyncException("MISSING_WAREHOUSE_HYC_CODE", "Warehouse HYC code missing for inventoryId=" + inventoryId);
    }

    private LocalDate toLocalDate(Date date) {
        if (date == null) {
            return LocalDate.now(ZONE_CN);
        }
        return date.toInstant().atZone(ZONE_CN).toLocalDate();
    }
}
