package com.lans.scm.hycsync.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lans.scm.bean.*;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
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
        List<HycGoodsRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, client::fetchGoods);
        Map<String, MappedGoods> hycByCode = new LinkedHashMap<>();
        for (HycGoodsRecord rec : hycList) {
            hycByCode.put(rec.inventoryCode(), HycDomainMapper.mapGoods(rec, table));
        }

        List<Goods> lansList = goodsService.list(new LambdaQueryWrapper<Goods>()
                .eq(Goods::getEnterpriseId, enterpriseId)
                .isNotNull(Goods::getCode)
                .ne(Goods::getCode, ""));
        Map<String, Goods> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Goods::getCode, g -> g, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, MappedGoods> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            MappedGoods hyc = entry.getValue();
            Goods lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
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
        List<HycSupplierRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, client::fetchSuppliers);
        Map<String, MappedSupplier> hycByCode = new LinkedHashMap<>();
        for (HycSupplierRecord rec : hycList) {
            hycByCode.put(rec.supplierCode(), HycDomainMapper.mapSupplier(rec, table));
        }

        List<Supplier> lansList = supplierService.list(new LambdaQueryWrapper<Supplier>()
                .eq(Supplier::getEnterpriseId, enterpriseId)
                .isNotNull(Supplier::getCode)
                .ne(Supplier::getCode, ""));
        Map<String, Supplier> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Supplier::getCode, s -> s, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, MappedSupplier> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            MappedSupplier hyc = entry.getValue();
            Supplier lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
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
        List<HycWarehouseRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, client::fetchWarehouses);
        Map<String, MappedWarehouse> hycByCode = new LinkedHashMap<>();
        for (HycWarehouseRecord rec : hycList) {
            hycByCode.put(rec.warehouseCode(), HycDomainMapper.mapWarehouse(rec, table));
        }

        List<Inventory> lansList = inventoryService.list(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getEnterpriseId, enterpriseId)
                .isNotNull(Inventory::getCode)
                .ne(Inventory::getCode, ""));
        Map<String, Inventory> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Inventory::getCode, w -> w, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, MappedWarehouse> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            MappedWarehouse hyc = entry.getValue();
            Inventory lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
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
        List<HycCustomerRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, client::fetchCustomers);
        Map<String, MappedCustomer> hycByCode = new LinkedHashMap<>();
        for (HycCustomerRecord rec : hycList) {
            hycByCode.put(rec.customerCode(), HycDomainMapper.mapCustomer(rec, table));
        }

        List<Customer> lansList = customerService.list(new LambdaQueryWrapper<Customer>()
                .eq(Customer::getEnterpriseId, enterpriseId)
                .isNotNull(Customer::getCode)
                .ne(Customer::getCode, ""));
        Map<String, Customer> lansByCode = lansList.stream()
                .collect(Collectors.toMap(Customer::getCode, c -> c, (a, b) -> a, LinkedHashMap::new));

        List<String> missing = new ArrayList<>();
        List<String> extra = new ArrayList<>();
        List<FieldMismatch> mismatches = new ArrayList<>();

        for (Map.Entry<String, MappedCustomer> entry : hycByCode.entrySet()) {
            String code = entry.getKey();
            MappedCustomer hyc = entry.getValue();
            Customer lans = lansByCode.get(code);
            if (lans == null) {
                missing.add(code);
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

    private EntityReconcileDiff reconcileSaleOrders(
            int enterpriseId, HycConnectionSpec spec, HycMappingTable table, HycClient client
    ) {
        List<HycSaleOrderRecord> hycList = masterDataSyncService.fetchAllPages(spec, null, client::fetchSaleOrders);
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
            return new OutboundWritebackReconcile(0, 0, List.of());
        }
        Set<Long> syncOrderIds = syncOrders.stream().map(OrdersSale::getId).collect(Collectors.toSet());
        List<OrdersSaleOutinv> outbounds = ordersSaleOutinvService.list(new LambdaQueryWrapper<OrdersSaleOutinv>()
                .eq(OrdersSaleOutinv::getEnterpriseId, enterpriseId)
                .in(OrdersSaleOutinv::getOrderSaleId, syncOrderIds)
                .orderByAsc(OrdersSaleOutinv::getId));

        Set<String> succeededCodes = auditService
                .listIdempotencyByStatus(enterpriseId, HycBizType.SALE_OUTBOUND, HycSyncStatus.SUCCESS)
                .stream()
                .map(HycSyncIdempotency::getExternalKey)
                .collect(Collectors.toSet());

        List<String> pendingOrFailed = new ArrayList<>();
        int writtenBack = 0;
        for (OrdersSaleOutinv outinv : outbounds) {
            if (succeededCodes.contains(outinv.getCode())) {
                writtenBack++;
            } else {
                pendingOrFailed.add(outinv.getCode());
            }
        }
        return new OutboundWritebackReconcile(outbounds.size(), writtenBack, pendingOrFailed);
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
        Map<Integer, String> goodsCodeById = goodsService.list(new LambdaQueryWrapper<Goods>()
                        .eq(Goods::getEnterpriseId, enterpriseId))
                .stream()
                .filter(g -> g.getId() != null && g.getCode() != null)
                .collect(Collectors.toMap(Goods::getId, Goods::getCode, (a, b) -> a));

        List<String> hycSignatures = hycDetails.stream()
                .map(d -> formatLineSignature(d.inventoryCode(), d.quantity(), d.amount()))
                .sorted()
                .toList();
        List<String> lansSignatures = lansItems.stream()
                .map(item -> {
                    String gCode = goodsCodeById.getOrDefault(item.getGoodsId(), "goodsId:" + item.getGoodsId());
                    BigDecimal qty = item.getOrderCount() != null ? item.getOrderCount() : BigDecimal.ZERO;
                    BigDecimal amt = item.getItemSum() != null ? item.getItemSum() : BigDecimal.ZERO;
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
