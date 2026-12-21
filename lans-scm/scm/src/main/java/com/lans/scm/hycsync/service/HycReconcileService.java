package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapping.MappedModels.*;
import com.lans.scm.hycsync.model.*;
import com.lans.scm.hycsync.port.HycClient;
import com.lans.scm.hycsync.web.HycWebDto.*;
import com.lans.scm.service.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class HycReconcileService {
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final ZoneId ZONE_CN = ZoneId.of("Asia/Shanghai");

    private final HycConfigService configService;
    private final HycClientRouter clientRouter;
    private final HycMasterDataSyncService masterDataSyncService;
    private final HycSyncAuditService auditService;
    private final GoodsService goodsService;
    private final SupplierService supplierService;
    private final InventoryService inventoryService;
    private final CustomerService customerService;
    private final OrdersSaleService ordersSaleService;
    private final OrderItemSaleService orderItemSaleService;
    private final OrdersSaleOutinvService ordersSaleOutinvService;

    public HycReconcileService(
            HycConfigService configService,
            HycClientRouter clientRouter,
            HycMasterDataSyncService masterDataSyncService,
            HycSyncAuditService auditService,
            GoodsService goodsService,
            SupplierService supplierService,
            InventoryService inventoryService,
            CustomerService customerService,
            OrdersSaleService ordersSaleService,
            OrderItemSaleService orderItemSaleService,
            OrdersSaleOutinvService ordersSaleOutinvService
    ) {
        this.configService = configService;
        this.clientRouter = clientRouter;
        this.masterDataSyncService = masterDataSyncService;
        this.auditService = auditService;
        this.goodsService = goodsService;
        this.supplierService = supplierService;
        this.inventoryService = inventoryService;
        this.customerService = customerService;
        this.ordersSaleService = ordersSaleService;
        this.orderItemSaleService = orderItemSaleService;
        this.ordersSaleOutinvService = ordersSaleOutinvService;
    }

    public HycReconcileReport reconcile(int enterpriseId) {
        HycSyncConfig config = configService.requireConfigEntity(enterpriseId);
        HycConnectionSpec spec = configService.toConnectionSpec(config);
        HycMappingTable table = configService.loadMappingTable(enterpriseId);
        HycClient client = clientRouter.route(spec.adapterMode());

        List<EntityReconcileDiff> entities = List.of(
                reconcileGoods(enterpriseId, spec, table, client),
                reconcileSuppliers(enterpriseId, spec, table, client),
                reconcileWarehouses(enterpriseId, spec, table, client),
                reconcileCustomers(enterpriseId, spec, table, client),
                reconcileSaleOrders(enterpriseId, spec, table, client)
        );
        OutboundWritebackReconcile outbound = reconcileOutboundWritebacks(enterpriseId);
        boolean balanced = entities.stream().allMatch(EntityReconcileDiff::isBalanced) && outbound.isBalanced();

        return new HycReconcileReport(
                balanced,
                LocalDateTime.now(ZONE_CN).format(TS_FMT),
                enterpriseId,
                entities,
                outbound
        );
    }

    private EntityReconcileDiff reconcileGoods(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, HycClient client
    ) {
        List<HycGoodsRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, HycMasterDataSyncService.PAGE_SIZE_GOODS, client::fetchGoods);
        Map<String, HycGoodsRecord> hycByCode = new LinkedHashMap<>();
        for (HycGoodsRecord rec : hycList) {
            hycByCode.put(rec.inventoryCode(), rec);
        }

        List<Goods> lansList = goodsService.list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterpriseId)
                .isNotNull(Goods::getHycCode)
                .ne(Goods::getHycCode, ""))
                .stream()
                .filter(g -> hasHycCode(g.getHycCode()))
                .toList();
        Map<String, Goods> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Goods::getHycCode, g -> g, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, HycGoodsRecord> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            Goods lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
                continue;
            }
            MappedGoods hyc = mapOrMismatch(code, () -> HycDomainMapper.mapGoods(entry.getValue(), table), mismatches);
            if (hyc == null) {
                continue;
            }
            compareField(mismatches, code, "name", hyc.name(), lans.getName());
            compareField(mismatches, code, "materialTypes", hyc.materialTypes(), lans.getMaterialTypes());
            compareField(mismatches, code, "saleType", String.valueOf(hyc.saleType()), String.valueOf(lans.getSaleType()));
            compareField(mismatches, code, "status", String.valueOf(hyc.status()), String.valueOf(lans.getStatus()));
            compareField(mismatches, code, "spec", hyc.spec(), lans.getSpec());
            compareField(mismatches, code, "barCode", hyc.barCode(), lans.getBarCode());
        }
        for (String code : lansByCode.keySet()) {
            if (!hycByCode.containsKey(code)) {
                extra.add(code);
            }
        }
        return buildDiff(HycBizType.GOODS.name(), hycByCode.size(), lansByCode.size(), missing, extra, mismatches);
    }

    private EntityReconcileDiff reconcileSuppliers(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, HycClient client
    ) {
        List<HycSupplierRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, HycMasterDataSyncService.PAGE_SIZE_PARTY, client::fetchSuppliers);
        Map<String, HycSupplierRecord> hycByCode = new LinkedHashMap<>();
        for (HycSupplierRecord rec : hycList) {
            hycByCode.put(rec.supplierCode(), rec);
        }

        List<Supplier> lansList = supplierService.list(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getEnterpriseId, enterpriseId)
                .isNotNull(Supplier::getHycCode)
                .ne(Supplier::getHycCode, ""))
                .stream()
                .filter(s -> hasHycCode(s.getHycCode()))
                .toList();
        Map<String, Supplier> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Supplier::getHycCode, s -> s, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, HycSupplierRecord> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            Supplier lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
                continue;
            }
            MappedSupplier hyc = mapOrMismatch(code, () -> HycDomainMapper.mapSupplier(entry.getValue(), table), mismatches);
            if (hyc == null) {
                continue;
            }
            compareField(mismatches, code, "supplierName", hyc.supplierName(), lans.getSupplierName());
            compareField(mismatches, code, "type", String.valueOf(hyc.supplierType()), String.valueOf(lans.getType()));
            compareField(mismatches, code, "status", String.valueOf(hyc.status()), String.valueOf(lans.getStatus()));
        }
        for (String code : lansByCode.keySet()) {
            if (!hycByCode.containsKey(code)) {
                extra.add(code);
            }
        }
        return buildDiff(HycBizType.SUPPLIER.name(), hycByCode.size(), lansByCode.size(), missing, extra, mismatches);
    }

    private EntityReconcileDiff reconcileWarehouses(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, HycClient client
    ) {
        List<HycWarehouseRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, HycMasterDataSyncService.PAGE_SIZE_WAREHOUSE, client::fetchWarehouses);
        Map<String, HycWarehouseRecord> hycByCode = new LinkedHashMap<>();
        for (HycWarehouseRecord rec : hycList) {
            hycByCode.put(rec.warehouseCode(), rec);
        }

        List<Inventory> lansList = inventoryService.list(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getEnterpriseId, enterpriseId)
                .isNotNull(Inventory::getHycCode)
                .ne(Inventory::getHycCode, ""))
                .stream()
                .filter(w -> hasHycCode(w.getHycCode()))
                .toList();
        Map<String, Inventory> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Inventory::getHycCode, w -> w, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, HycWarehouseRecord> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            Inventory lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
                continue;
            }
            MappedWarehouse hyc = mapOrMismatch(code, () -> HycDomainMapper.mapWarehouse(entry.getValue(), table), mismatches);
            if (hyc == null) {
                continue;
            }
            compareField(mismatches, code, "inventoryName", hyc.inventoryName(), lans.getInventoryName());
            compareField(mismatches, code, "status", String.valueOf(hyc.status()), String.valueOf(lans.getStatus()));
        }
        for (String code : lansByCode.keySet()) {
            if (!hycByCode.containsKey(code)) {
                extra.add(code);
            }
        }
        return buildDiff(HycBizType.WAREHOUSE.name(), hycByCode.size(), lansByCode.size(), missing, extra, mismatches);
    }

    private EntityReconcileDiff reconcileCustomers(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, HycClient client
    ) {
        List<HycCustomerRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, HycMasterDataSyncService.PAGE_SIZE_PARTY, client::fetchCustomers);
        Map<String, HycCustomerRecord> hycByCode = new LinkedHashMap<>();
        for (HycCustomerRecord rec : hycList) {
            hycByCode.put(rec.customerCode(), rec);
        }

        List<Customer> lansList = customerService.list(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getEnterpriseId, enterpriseId)
                .isNotNull(Customer::getHycCode)
                .ne(Customer::getHycCode, ""))
                .stream()
                .filter(c -> hasHycCode(c.getHycCode()))
                .toList();
        Map<String, Customer> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Customer::getHycCode, c -> c, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, HycCustomerRecord> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            Customer lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
                continue;
            }
            MappedCustomer hyc = mapOrMismatch(code, () -> HycDomainMapper.mapCustomer(entry.getValue(), table), mismatches);
            if (hyc == null) {
                continue;
            }
            compareField(mismatches, code, "name", hyc.name(), lans.getName());
            compareField(mismatches, code, "status", String.valueOf(hyc.status()), String.valueOf(lans.getStatus()));
        }
        for (String code : lansByCode.keySet()) {
            if (!hycByCode.containsKey(code)) {
                extra.add(code);
            }
        }
        return buildDiff(HycBizType.CUSTOMER.name(), hycByCode.size(), lansByCode.size(), missing, extra, mismatches);
    }

    private static boolean hasHycCode(String hycCode) {
        return hycCode != null && !hycCode.isBlank();
    }

    private <M> M mapOrMismatch(String code, java.util.function.Supplier<M> mapper, List<FieldMismatch> mismatches) {
        try {
            return mapper.get();
        } catch (HycSyncException ex) {
            mismatches.add(new FieldMismatch(
                    code,
                    "mapping",
                    "HYC side: " + ex.getCode() + ": " + ex.getMessage(),
                    "LANS side: field mapping missing or disabled for this record"
            ));
            return null;
        }
    }

    private EntityReconcileDiff reconcileSaleOrders(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, HycClient client
    ) {
        List<HycSaleOrderRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, HycMasterDataSyncService.PAGE_SIZE_ORDER, client::fetchSaleOrders);
        Map<String, HycSaleOrderRecord> eligibleByCode = new LinkedHashMap<>();
        for (HycSaleOrderRecord rec : hycList) {
            if (HycDomainMapper.isSaleOrderEligible(rec, table)) {
                eligibleByCode.put(rec.orderCode(), rec);
            }
        }

        List<OrdersSale> lansList = ordersSaleService.list(new LambdaQueryWrapper<OrdersSale>()
                .eq(OrdersSale::getEnterpriseId, enterpriseId)
                .eq(OrdersSale::getOrderSource, HycDomainMapper.ORDER_SOURCE_CHANJET_SYNC));
        Map<String, OrdersSale> lansByCode = lansList.stream()
                .filter(o -> o.getHycOrderCode() != null && !o.getHycOrderCode().isBlank())
                .collect(Collectors.toMap(OrdersSale::getHycOrderCode, o -> o, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, HycSaleOrderRecord> entry : eligibleByCode.entrySet()) {
            String code = entry.getKey();
            HycSaleOrderRecord hyc = entry.getValue();
            OrdersSale lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
                continue;
            }
            compareField(mismatches, code, "hycOrderId", hyc.orderId(), lans.getHycOrderId());
            BigDecimal hycSum = hyc.details().stream()
                    .map(HycSaleOrderDetailRecord::amount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal lansSum = lans.getSum() != null ? lans.getSum() : BigDecimal.ZERO;
            if (hycSum.compareTo(lansSum) != 0) {
                mismatches.add(new FieldMismatch(code, "sum", hycSum.toPlainString(), lansSum.toPlainString()));
            }
            compareField(mismatches, code, "countTotal", String.valueOf(hyc.details().size()), String.valueOf(lans.getCountTotal()));
            compareSaleOrderLines(enterpriseId, code, hyc.details(), lans.getId(), mismatches);
        }
        for (String code : lansByCode.keySet()) {
            if (!eligibleByCode.containsKey(code)) {
                extra.add(code);
            }
        }
        return buildDiff(HycBizType.SALE_ORDER.name(), eligibleByCode.size(), lansByCode.size(), missing, extra, mismatches);
    }

    private OutboundWritebackReconcile reconcileOutboundWritebacks(int enterpriseId) {
        List<OrdersSale> syncOrders = ordersSaleService.list(new LambdaQueryWrapper<OrdersSale>()
                .eq(OrdersSale::getEnterpriseId, enterpriseId)
                .eq(OrdersSale::getOrderSource, HycDomainMapper.ORDER_SOURCE_CHANJET_SYNC));
        if (syncOrders.isEmpty()) {
            return new OutboundWritebackReconcile(0, 0, List.of(), List.of());
        }
        Set<Long> syncOrderIds = syncOrders.stream().map(OrdersSale::getId).collect(Collectors.toSet());
        List<OrdersSaleOutinv> outbounds = ordersSaleOutinvService.list(new LambdaQueryWrapper<OrdersSaleOutinv>()
                .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                .in(OrdersSaleOutinv::getOrderSaleId, syncOrderIds)
                .orderByAsc(OrdersSaleOutinv::getId));

        Set<String> succeededCodes = auditService.listRealSucceededOutboundKeys(enterpriseId);
        Set<String> verifyRequiredCodes = new HashSet<>(auditService.listVerifyRequiredCodes(enterpriseId));

        List<String> pendingOrFailed = new ArrayList<>();
        List<String> verifyRequired = new ArrayList<>();
        int writtenBack = 0;
        for (OrdersSaleOutinv outinv : outbounds) {
            String code = outinv.getCode();
            if (succeededCodes.contains(code)) {
                writtenBack++;
            } else if (verifyRequiredCodes.contains(code)) {
                verifyRequired.add(code);
            } else {
                pendingOrFailed.add(code);
            }
        }
        return new OutboundWritebackReconcile(outbounds.size(), writtenBack, pendingOrFailed, verifyRequired);
    }

    private void compareSaleOrderLines(
            int enterpriseId,
            String orderCode,
            List<HycSaleOrderDetailRecord> hycDetails,
            Long lansOrderId,
            List<FieldMismatch> mismatches
    ) {
        List<OrderItemSale> lansItems = orderItemSaleService.list(new LambdaQueryWrapper<OrderItemSale>()
                .eq(OrderItemSale::getOrderId, lansOrderId));
        // Line identity is the goods HYC code, never the local business code
        // (which a tenant may rename freely). Only the goods referenced by this
        // order's lines are loaded.
        Set<Integer> referencedGoodsIds = lansItems.stream()
                .map(OrderItemSale::getGoodsId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Integer, String> hycCodeByGoodsId = new HashMap<>();
        if (!referencedGoodsIds.isEmpty()) {
            for (Goods goods : goodsService.listByIds(referencedGoodsIds)) {
                if (goods.getId() != null && Integer.valueOf(enterpriseId).equals(goods.getEnterpriseId())
                        && hasHycCode(goods.getHycCode())) {
                    hycCodeByGoodsId.put(goods.getId(), goods.getHycCode());
                }
            }
        }

        List<String> hycSignatures = hycDetails.stream()
                .map(d -> formatLineSignature(d.inventoryCode(), d.quantity(), d.amount()))
                .sorted()
                .toList();
        List<String> lansSignatures = lansItems.stream()
                .map(item -> {
                    BigDecimal qty = item.getOrderCount() != null ? item.getOrderCount() : BigDecimal.ZERO;
                    BigDecimal amt = item.getItemSum() != null ? item.getItemSum() : BigDecimal.ZERO;
                    // A line whose goods carry no external identity is flagged
                    // explicitly so it can never be matched by coincidence.
                    String gCode = hycCodeByGoodsId.containsKey(item.getGoodsId())
                            ? hycCodeByGoodsId.get(item.getGoodsId())
                            : "missing-hycCode:goodsId=" + item.getGoodsId();
                    return formatLineSignature(gCode, qty, amt);
                })
                .sorted()
                .toList();

        if (!hycSignatures.equals(lansSignatures)) {
            mismatches.add(new FieldMismatch(
                    orderCode,
                    "lines",
                    String.join("; ", hycSignatures),
                    String.join("; ", lansSignatures)
            ));
        }
    }

    private String formatLineSignature(String goodsCode, BigDecimal quantity, BigDecimal amount) {
        String normQty = quantity == null ? "0" : quantity.stripTrailingZeros().toPlainString();
        String normAmt = amount == null ? "0" : amount.stripTrailingZeros().toPlainString();
        return goodsCode + ":" + normQty + ":" + normAmt;
    }

    private EntityReconcileDiff buildDiff(
            String entityType,
            int hycCount,
            int lansCount,
            List<String> missing,
            List<String> extra,
            List<FieldMismatch> mismatches
    ) {
        long mismatchedCodes = mismatches.stream().map(FieldMismatch::code).distinct().count();
        int matchedCount = Math.max(0, hycCount - missing.size() - (int) mismatchedCodes);
        return new EntityReconcileDiff(entityType, hycCount, lansCount, matchedCount, missing, extra, mismatches);
    }

    private void compareField(List<FieldMismatch> mismatches, String code, String field, String hycValue, String lansValue) {
        String normHyc = hycValue == null ? "" : hycValue.trim();
        String normLans = lansValue == null ? "" : lansValue.trim();
        if (!Objects.equals(normHyc, normLans)) {
            mismatches.add(new FieldMismatch(code, field, normHyc, normLans));
        }
    }
}
