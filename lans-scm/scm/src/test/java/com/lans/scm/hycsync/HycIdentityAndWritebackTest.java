package com.lans.scm.hycsync;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.lans.scm.bean.Customer;
import com.lans.scm.bean.CustomerType;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.Goods;
import com.lans.scm.bean.GoodsUnit;
import com.lans.scm.bean.Goodstype;
import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrderItemSaleOut;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.bean.OrdersSaleOutinv;
import com.lans.scm.bean.SettleCustomer;
import com.lans.scm.bean.Supplier;
import com.lans.scm.bean.SupplierTypes;
import com.lans.scm.bean.Unit;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapper.HycExternalLinkMapper;
import com.lans.scm.hycsync.mapper.HycSyncIdempotencyMapper;
import com.lans.scm.hycsync.mapper.HycSyncLogMapper;
import com.lans.scm.hycsync.model.HycAdapterMode;
import com.lans.scm.hycsync.model.HycSaleOrderDetailRecord;
import com.lans.scm.hycsync.model.HycSaleOrderRecord;
import com.lans.scm.hycsync.model.HycBizType;
import com.lans.scm.hycsync.model.HycConnectionSpec;
import com.lans.scm.hycsync.model.HycCustomerRecord;
import com.lans.scm.hycsync.model.HycGoodsRecord;
import com.lans.scm.hycsync.model.HycPage;
import com.lans.scm.hycsync.model.HycPageRequest;
import com.lans.scm.hycsync.model.HycRecordStatus;
import com.lans.scm.hycsync.model.HycSaleOutboundAck;
import com.lans.scm.hycsync.model.HycSaleOutboundPushRequest;
import com.lans.scm.hycsync.model.HycSyncDirection;
import com.lans.scm.hycsync.model.HycSyncStatus;
import com.lans.scm.hycsync.model.HycSupplierRecord;
import com.lans.scm.hycsync.model.HycWarehouseRecord;
import com.lans.scm.hycsync.port.HycClient;
import com.lans.scm.hycsync.service.HycConfigService;
import com.lans.scm.hycsync.service.HycMasterDataSyncService;
import com.lans.scm.hycsync.service.HycOutboundWritebackService;
import com.lans.scm.hycsync.service.HycReconcileService;
import com.lans.scm.hycsync.service.HycSyncAuditService;
import com.lans.scm.hycsync.service.HycSyncAuditService.FailClaimOutcome;
import com.lans.scm.hycsync.web.HycWebDto.EntityReconcileDiff;
import com.lans.scm.hycsync.web.HycWebDto.FieldMismatch;
import com.lans.scm.hycsync.web.HycWebDto.HycReconcileReport;
import com.lans.scm.service.CustomerService;
import com.lans.scm.service.CustomerTypeService;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.GoodsService;
import com.lans.scm.service.GoodsUnitService;
import com.lans.scm.service.GoodstypeService;
import com.lans.scm.service.InventoryService;
import com.lans.scm.service.OrderItemSaleService;
import com.lans.scm.service.OrderItemSaleinvoutService;
import com.lans.scm.service.OrdersSaleOutinvService;
import com.lans.scm.service.OrdersSaleService;
import com.lans.scm.service.SettleCustomerService;
import com.lans.scm.service.SupplierService;
import com.lans.scm.service.SupplierTypeService;
import com.lans.scm.service.UnitService;
import com.lans.scm.util.UnitCheckUtils;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.http.converter.json.Jackson2ObjectMapperBuilder;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiFunction;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Regression tests for the hycCode external identity rollout:
 * master data upserts must not hijack manual records sharing a business code,
 * reconcile must key on hycCode only, outbound write-back must push hycCode
 * and honour the outbound claim ownership.
 */
class HycIdentityAndWritebackTest {

    private static final int ENT = 1;
    private static final String TS = "2026-01-01 00:00:00";
    private static final HycMappingTable TABLE = HycMappingTable.defaultsOnly();
    private static final HycConnectionSpec SPEC = new HycConnectionSpec(7, "https://hyc.example.com", "book-1", "app-key", "app-secret", HycAdapterMode.REAL, 10000, 3, null, null, null, "demo", 0L, false);

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Goods.class);
        TableInfoHelper.initTableInfo(assistant, Supplier.class);
        TableInfoHelper.initTableInfo(assistant, Inventory.class);
        TableInfoHelper.initTableInfo(assistant, Customer.class);
        TableInfoHelper.initTableInfo(assistant, Dept.class);
        TableInfoHelper.initTableInfo(assistant, OrdersSale.class);
        TableInfoHelper.initTableInfo(assistant, OrdersSaleOutinv.class);
        TableInfoHelper.initTableInfo(assistant, OrderItemSaleOut.class);
        TableInfoHelper.initTableInfo(assistant, HycSyncIdempotency.class);
    }

    private static HycExternalLinkMapper externalLinkMapper() {
        return mock(HycExternalLinkMapper.class);
    }

    @SuppressWarnings("unchecked")
    private static <T> ArgumentCaptor<LambdaQueryWrapper<T>> wrapperCaptor() {
        return (ArgumentCaptor<LambdaQueryWrapper<T>>) (ArgumentCaptor<?>) ArgumentCaptor.forClass(LambdaQueryWrapper.class);
    }

    private static <T> HycPage<T> page(List<T> list) {
        return new HycPage<>(1, 50, list.size(), false, list);
    }

    private static void runTxInline(TransactionTemplate txTemplate) {
        doAnswer(inv -> {
            Consumer<TransactionStatus> action = inv.getArgument(0);
            action.accept(null);
            return null;
        }).when(txTemplate).executeWithoutResult(any());
    }

    private static HycSyncAuditService auditMock() {
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        when(auditService.findIdempotency(anyInt(), any(), anyString())).thenReturn(Optional.empty());
        when(auditService.upsertIdempotency(anyInt(), any(), anyString(), any(), any(), any(), any(), any(), anyBoolean()))
                .thenReturn(new HycSyncIdempotency());
        return auditService;
    }

    private static HycMasterDataSyncService masterDataService(
            HycSyncAuditService auditService,
            TransactionTemplate txTemplate,
            GoodsService goodsService,
            SupplierService supplierService,
            InventoryService inventoryService,
            CustomerService customerService,
            GoodstypeService goodstypeService,
            UnitService unitService,
            GoodsUnitService goodsUnitService,
            DeptService deptService,
            SupplierTypeService supplierTypeService,
            CustomerTypeService customerTypeService,
            SettleCustomerService settleCustomerService
    ) {
        return masterDataService(auditService, txTemplate, goodsService, supplierService, inventoryService,
                customerService, goodstypeService, unitService, goodsUnitService, deptService, supplierTypeService,
                customerTypeService, settleCustomerService, externalLinkMapper());
    }

    private static HycMasterDataSyncService masterDataService(
            HycSyncAuditService auditService,
            TransactionTemplate txTemplate,
            GoodsService goodsService,
            SupplierService supplierService,
            InventoryService inventoryService,
            CustomerService customerService,
            GoodstypeService goodstypeService,
            UnitService unitService,
            GoodsUnitService goodsUnitService,
            DeptService deptService,
            SupplierTypeService supplierTypeService,
            CustomerTypeService customerTypeService,
            SettleCustomerService settleCustomerService,
            HycExternalLinkMapper externalLinkMapper
    ) {
        return new HycMasterDataSyncService(
                mock(HycClientRouter.class), auditService, goodsService, goodstypeService, unitService,
                goodsUnitService, mock(UnitCheckUtils.class), supplierService, supplierTypeService,
                inventoryService, deptService, customerService, customerTypeService, settleCustomerService,
                txTemplate, externalLinkMapper);
    }

    // ------------------------------------------------------------------
    // 1) Master data sync must not hijack manual records with the same
    //    business code: lookup is keyed on (enterpriseId, hycCode) only,
    //    and upserts always stamp hycCode.
    // ------------------------------------------------------------------

    @Test
    void goodsSyncCreatesSeparateRecordInsteadOfHijackingManualRecordWithSameCode() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        GoodsService goodsService = mock(GoodsService.class);
        GoodstypeService goodstypeService = mock(GoodstypeService.class);
        UnitService unitService = mock(UnitService.class);
        GoodsUnitService goodsUnitService = mock(GoodsUnitService.class);
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, goodsService,
                mock(SupplierService.class), mock(InventoryService.class), mock(CustomerService.class),
                goodstypeService, unitService, goodsUnitService, mock(DeptService.class),
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class));

        runTxInline(txTemplate);
        // hycCode lookup misses because the manual record has hycCode == null
        when(goodsService.getOne(any(), eq(false))).thenReturn(null);
        when(goodsService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Goods.class).setId(9);
            return true;
        });
        Goodstype category = new Goodstype();
        category.setId(7);
        category.setPath("7");
        when(goodstypeService.getOne(any(), eq(false))).thenReturn(category);
        Unit unit = new Unit();
        unit.setId(2);
        when(unitService.getOne(any(), eq(false))).thenReturn(unit);
        GoodsUnit goodsUnit = new GoodsUnit();
        goodsUnit.setUnitBaseId(2);
        goodsUnit.setUnitId(2);
        when(goodsUnitService.getOne(any(), eq(false))).thenReturn(goodsUnit);

        HycGoodsRecord record = new HycGoodsRecord("HYC-G1", "同名货品", "500g", "6901", "盒", "糕点",
                List.of("销售"), null, HycRecordStatus.ENABLED, TS, false);

        assertTrue(service.syncSingleGoods(ENT, record, TABLE));

        ArgumentCaptor<Goods> saved = ArgumentCaptor.forClass(Goods.class);
        verify(goodsService).save(saved.capture());
        verify(goodsService, never()).updateById(any());
        Goods entity = saved.getValue();
        assertEquals("HYC-G1", entity.getHycCode());
        assertEquals("HYC-G1", entity.getCode());
        assertEquals(ENT, entity.getEnterpriseId());
        assertEquals(9, entity.getId());

        ArgumentCaptor<LambdaQueryWrapper<Goods>> lookup = wrapperCaptor();
        verify(goodsService).getOne(lookup.capture(), eq(false));
        String segment = lookup.getValue().getSqlSegment();
        assertTrue(segment.contains("hycCode ="), "lookup must filter on hycCode, got: " + segment);
        assertFalse(segment.contains("code ="), "lookup must not fall back to the business code, got: " + segment);
    }

    @Test
    void supplierSyncCreatesSeparateRecordInsteadOfHijackingManualRecordWithSameCode() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        SupplierService supplierService = mock(SupplierService.class);
        SupplierTypeService supplierTypeService = mock(SupplierTypeService.class);
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                supplierService, mock(InventoryService.class), mock(CustomerService.class), mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), mock(DeptService.class),
                supplierTypeService, mock(CustomerTypeService.class), mock(SettleCustomerService.class));

        runTxInline(txTemplate);
        when(supplierService.getOne(any(), eq(false))).thenReturn(null);
        when(supplierService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Supplier.class).setId(12);
            return true;
        });
        SupplierTypes supplierType = new SupplierTypes();
        supplierType.setId(4);
        supplierType.setPath("4");
        when(supplierTypeService.getOne(any(), eq(false))).thenReturn(supplierType);

        HycSupplierRecord record = new HycSupplierRecord("HYC-S1", "同名供应商", "总部供应商",
                "张三", "138", "地址", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleSupplier(ENT, record, TABLE));

        ArgumentCaptor<Supplier> saved = ArgumentCaptor.forClass(Supplier.class);
        verify(supplierService).save(saved.capture());
        verify(supplierService, never()).updateById(any());
        assertEquals("HYC-S1", saved.getValue().getHycCode());
        assertEquals(ENT, saved.getValue().getEnterpriseId());

        ArgumentCaptor<LambdaQueryWrapper<Supplier>> lookup = wrapperCaptor();
        verify(supplierService).getOne(lookup.capture(), eq(false));
        String segment = lookup.getValue().getSqlSegment();
        assertTrue(segment.contains("hycCode ="), "lookup must filter on hycCode, got: " + segment);
        assertFalse(segment.contains("code ="), "lookup must not fall back to the business code, got: " + segment);
    }

    @Test
    void warehouseSyncCreatesSeparateRecordInsteadOfHijackingManualRecordWithSameCode() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        InventoryService inventoryService = mock(InventoryService.class);
        DeptService deptService = mock(DeptService.class);
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                mock(SupplierService.class), inventoryService, mock(CustomerService.class), mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), deptService,
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class));

        runTxInline(txTemplate);
        when(inventoryService.getOne(any(), eq(false))).thenReturn(null);
        when(inventoryService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Inventory.class).setId(13);
            return true;
        });
        Dept dept = new Dept();
        dept.setId(3);
        when(deptService.getOne(any(), eq(false))).thenReturn(dept);

        HycWarehouseRecord record = new HycWarehouseRecord("HYC-W1", "同名仓库", "加工中心(门店仓库)",
                "李四", "139", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleWarehouse(ENT, record, TABLE));

        ArgumentCaptor<Inventory> saved = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryService).save(saved.capture());
        verify(inventoryService, never()).updateById(any());
        assertEquals("HYC-W1", saved.getValue().getHycCode());
        assertEquals(ENT, saved.getValue().getEnterpriseId());

        ArgumentCaptor<LambdaQueryWrapper<Inventory>> lookup = wrapperCaptor();
        verify(inventoryService).getOne(lookup.capture(), eq(false));
        String segment = lookup.getValue().getSqlSegment();
        assertTrue(segment.contains("hycCode ="), "lookup must filter on hycCode, got: " + segment);
        assertFalse(segment.contains("code ="), "lookup must not fall back to the business code, got: " + segment);
    }

    @Test
    void customerSyncCreatesSeparateRecordInsteadOfHijackingManualRecordWithSameCode() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        CustomerService customerService = mock(CustomerService.class);
        SettleCustomerService settleCustomerService = mock(SettleCustomerService.class);
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                mock(SupplierService.class), mock(InventoryService.class), customerService, mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), mock(DeptService.class),
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), settleCustomerService);

        runTxInline(txTemplate);
        when(customerService.getOne(any(), eq(false))).thenReturn(null);
        when(customerService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Customer.class).setId(14);
            return true;
        });
        when(settleCustomerService.getOne(any(), eq(false))).thenReturn(new SettleCustomer());

        HycCustomerRecord record = new HycCustomerRecord("HYC-C1", "同名客户", null,
                "王五", "137", "地址", "备注", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleCustomer(ENT, record, TABLE));

        ArgumentCaptor<Customer> saved = ArgumentCaptor.forClass(Customer.class);
        verify(customerService).save(saved.capture());
        verify(customerService, never()).updateById(any());
        assertEquals("HYC-C1", saved.getValue().getHycCode());
        assertEquals(ENT, saved.getValue().getEnterpriseId());

        ArgumentCaptor<LambdaQueryWrapper<Customer>> lookup = wrapperCaptor();
        verify(customerService).getOne(lookup.capture(), eq(false));
        String segment = lookup.getValue().getSqlSegment();
        assertTrue(segment.contains("hycCode ="), "lookup must filter on hycCode, got: " + segment);
        assertFalse(segment.contains("code ="), "lookup must not fall back to the business code, got: " + segment);
    }

    // ------------------------------------------------------------------
    // 2) Reconcile only compares hycCode-bearing records; manual records
    //    are never reported as extraInLans and unmapped HYC records come
    //    back as field mismatches instead of blowing up the endpoint.
    // ------------------------------------------------------------------

    @Test
    void reconcileIgnoresManualMasterDataAndReportsMappingGapsAsFieldMismatches() {
        HycConfigService configService = mock(HycConfigService.class);
        HycClientRouter router = mock(HycClientRouter.class);
        HycMasterDataSyncService masterDataSyncService = mock(HycMasterDataSyncService.class);
        GoodsService goodsService = mock(GoodsService.class);
        HycClient client = mock(HycClient.class);
        HycReconcileService service = new HycReconcileService(
                configService, router, masterDataSyncService, mock(HycSyncAuditService.class), goodsService,
                mock(SupplierService.class), mock(InventoryService.class), mock(CustomerService.class),
                mock(OrdersSaleService.class), mock(OrderItemSaleService.class), mock(OrdersSaleOutinvService.class));

        when(configService.requireConfigEntity(ENT)).thenReturn(new HycSyncConfig());
        when(configService.toConnectionSpec(any())).thenReturn(SPEC);
        when(configService.loadMappingTable(ENT)).thenReturn(TABLE);
        when(router.route(any())).thenReturn(client);

        HycGoodsRecord unmapped = new HycGoodsRecord("HYC-G1", "货品A", null, null, "盒", "糕点",
                List.of("未知用途"), null, HycRecordStatus.ENABLED, TS, false);
        HycGoodsRecord mapped = new HycGoodsRecord("HYC-G2", "货品B旧名", null, null, "盒", "糕点",
                List.of("销售"), null, HycRecordStatus.ENABLED, TS, false);
        when(client.fetchGoods(eq(SPEC), any())).thenReturn(page(List.of(unmapped, mapped)));
        when(client.fetchSuppliers(eq(SPEC), any())).thenReturn(page(List.of()));
        when(client.fetchWarehouses(eq(SPEC), any())).thenReturn(page(List.of()));
        when(client.fetchCustomers(eq(SPEC), any())).thenReturn(page(List.of()));
        when(client.fetchSaleOrders(eq(SPEC), any())).thenReturn(page(List.of()));
        when(masterDataSyncService.fetchAllPages(eq(SPEC), isNull(), anyInt(), any())).thenAnswer(inv -> {
            BiFunction<HycConnectionSpec, HycPageRequest, HycPage<Object>> fetcher = inv.getArgument(3);
            return fetcher.apply(SPEC, HycPageRequest.of(1, 50, null)).list();
        });

        Goods manual = new Goods();
        manual.setId(21);
        manual.setEnterpriseId(ENT);
        manual.setCode("HYC-G1");
        manual.setHycCode(null);
        manual.setName("货品A");
        Goods g1 = new Goods();
        g1.setId(22);
        g1.setEnterpriseId(ENT);
        g1.setHycCode("HYC-G1");
        g1.setName("货品A");
        Goods g2 = new Goods();
        g2.setId(23);
        g2.setEnterpriseId(ENT);
        g2.setHycCode("HYC-G2");
        g2.setName("货品B新名");
        when(goodsService.list(ArgumentMatchers.<Wrapper<Goods>>any())).thenReturn(new ArrayList<>(List.of(manual, g1, g2)));

        HycReconcileReport report = service.reconcile(ENT);

        EntityReconcileDiff goodsDiff = report.entities().get(0);
        assertEquals(List.of(), goodsDiff.extraInLans(), "manual native records must not be reported as extra");
        assertEquals(List.of(), goodsDiff.missingInLans());
        assertTrue(goodsDiff.fieldMismatches().stream()
                .anyMatch(m -> "HYC-G1".equals(m.code()) && "mapping".equals(m.field())));
        assertTrue(goodsDiff.fieldMismatches().stream()
                .anyMatch(m -> "HYC-G2".equals(m.code()) && "name".equals(m.field())));
        assertFalse(report.balanced());

        ArgumentCaptor<LambdaQueryWrapper<Goods>> listWrapper = wrapperCaptor();
        verify(goodsService).list(listWrapper.capture());
        String segment = listWrapper.getValue().getSqlSegment();
        assertTrue(segment.contains("hycCode IS NOT NULL"), "reconcile must only pull hycCode records, got: " + segment);
    }

    // ------------------------------------------------------------------
    // 3) Outbound write-back pushes hycCode (even when the business code
    //    was renamed) and rejects records from another tenant.
    // ------------------------------------------------------------------

    private OrdersSaleOutinv outboundFixture() {
        OrdersSale order = new OrdersSale();
        order.setId(100L);
        order.setEnterpriseId(ENT);
        order.setCustomerId(5);
        order.setCode("SO-100");
        order.setOrderSource("CHANJET_SYNC");
        order.setExecuteState(2);
        order.setAllToChuku(true);
        order.setHycOrderId("HYC-O1");
        order.setHycOrderCode("HC-001");

        OrdersSaleOutinv outinv = new OrdersSaleOutinv();
        outinv.setId(11L);
        outinv.setEnterpriseId(ENT);
        outinv.setCode("OUT-001");
        outinv.setOrderSaleId(100L);
        outinv.setDbilldate(new Date());
        return outinv;
    }

    private OrderItemSaleOut outboundLineFixture() {
        OrderItemSaleOut item = new OrderItemSaleOut();
        item.setOrderId(11L);
        item.setSaleItemId(71L);
        item.setGoodsId(7);
        item.setInventoryId(3);
        item.setGoodsUnit("盒");
        item.setInvOutCount(new BigDecimal("2"));
        item.setPrice(new BigDecimal("3.5"));
        item.setSum(new BigDecimal("7"));
        return item;
    }

    private OrdersSale parentOrderFixture() {
        OrdersSale order = new OrdersSale();
        order.setId(100L);
        order.setEnterpriseId(ENT);
        order.setCustomerId(5);
        order.setCode("SO-100");
        order.setOrderSource("CHANJET_SYNC");
        order.setExecuteState(2);
        order.setAllToChuku(true);
        order.setHycOrderId("HYC-O1");
        order.setHycOrderCode("HC-001");
        return order;
    }

    /**
     * Stubs the common write-back fixture: outbound lookup, parent order,
     * customer/goods/inventory (with an optional mutator to break one of
     * them, e.g. cross-tenant or blank hycCode) and outbound detail line.
     */
    private void stubWritebackFixtures(
            HycClientRouter router,
            HycClient client,
            HycSyncAuditService auditService,
            OrdersSaleService ordersSaleService,
            OrdersSaleOutinvService ordersSaleOutinvService,
            OrderItemSaleinvoutService orderItemSaleinvoutService,
            CustomerService customerService,
            GoodsService goodsService,
            InventoryService inventoryService,
            Consumer<Customer> customerMutator,
            Consumer<Goods> goodsMutator,
            Consumer<Inventory> warehouseMutator
    ) {
        OrdersSaleOutinv outinv = outboundFixture();
        when(ordersSaleOutinvService.getOne(any(), eq(false))).thenReturn(outinv);
        when(ordersSaleService.getById(100L)).thenReturn(parentOrderFixture());
        when(auditService.payloadHash(any())).thenReturn("hash");
        when(auditService.lastRequestPayload(ENT, HycBizType.SALE_ORDER, "HC-001")).thenReturn("REAL:book-1");
        when(auditService.lastRequestPayload(ENT, HycBizType.GOODS, "HYC-G1")).thenReturn("{\"lotCtrlEnabled\":false}");
        when(auditService.markSending(anyInt(), any(), any(), any(), any(), any())).thenReturn(true);
        when(router.route(any())).thenReturn(client);

        Customer customer = new Customer();
        customer.setId(5);
        customer.setEnterpriseId(ENT);
        customer.setCode("C-RENAMED");
        customer.setHycCode("HYC-C1");
        if (customerMutator != null) {
            customerMutator.accept(customer);
        }
        when(customerService.getById(5)).thenReturn(customer);

        Goods goods = new Goods();
        goods.setId(7);
        goods.setEnterpriseId(ENT);
        goods.setCode("G-RENAMED");
        goods.setHycCode("HYC-G1");
        goods.setTaxrate("13");
        if (goodsMutator != null) {
            goodsMutator.accept(goods);
        }
        when(goodsService.getById(7)).thenReturn(goods);

        Inventory inventory = new Inventory();
        inventory.setId(3);
        inventory.setEnterpriseId(ENT);
        inventory.setCode("W-RENAMED");
        inventory.setHycCode("HYC-W1");
        if (warehouseMutator != null) {
            warehouseMutator.accept(inventory);
        }
        when(inventoryService.getById(3)).thenReturn(inventory);

        when(orderItemSaleinvoutService.list(ArgumentMatchers.<Wrapper<OrderItemSaleOut>>any())).thenReturn(List.of(outboundLineFixture()));
    }

    private static GoodsUnit baseGoodsUnit() {
        GoodsUnit goodsUnit = new GoodsUnit();
        goodsUnit.setUnitBaseId(2);
        goodsUnit.setUnitId(2);
        return goodsUnit;
    }

    /** Claims the outbound for the real adapter and reports a still-owned failure. */
    private static void stubOwnedClaim(HycSyncAuditService auditService) {
        when(auditService.tryClaimOutbound(ENT, "OUT-001", 11L)).thenReturn(Optional.of("claim-1"));
        when(auditService.failOutboundClaim(eq(ENT), eq("OUT-001"), eq("claim-1"), eq(11L), any(), any()))
                .thenReturn(new FailClaimOutcome(true, 1));
    }

    private HycOutboundWritebackService writebackService(
            HycClientRouter router,
            HycSyncAuditService auditService,
            OrdersSaleService ordersSaleService,
            OrdersSaleOutinvService ordersSaleOutinvService,
            OrderItemSaleinvoutService orderItemSaleinvoutService,
            CustomerService customerService,
            GoodsService goodsService,
            InventoryService inventoryService
    ) {
        OrderItemSaleService source = mock(OrderItemSaleService.class);
        OrderItemSale line = new OrderItemSale();
        line.setOrderId(100L);
        line.setEnterpriseId(ENT);
        line.setGoodsId(7);
        line.setHycOrderDetailId("7701");
        when(source.getById(71L)).thenReturn(line);
        return new HycOutboundWritebackService(
                router, auditService, ordersSaleService, ordersSaleOutinvService, orderItemSaleinvoutService,
                source, customerService, goodsService, inventoryService, new ObjectMapper());
    }

    @Test
    void outboundWritebackUsesHycCodesEvenWhenBusinessCodeWasRenamed() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycClient client = mock(HycClient.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, client, auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService, null, null, null);
        when(auditService.tryClaimOutbound(ENT, "OUT-001", 11L)).thenReturn(Optional.of("claim-1"));

        AtomicReference<HycSaleOutboundPushRequest> pushed = new AtomicReference<>();
        when(client.pushSaleOutbound(eq(SPEC), any())).thenAnswer(inv -> {
            pushed.set(inv.getArgument(1, HycSaleOutboundPushRequest.class));
            return new HycSaleOutboundAck("bill-1", "HB-001", false);
        });
        when(auditService.completeOutboundClaim(eq(ENT), eq("OUT-001"), eq("claim-1"), eq(11L), any(), eq("HB-001"), any()))
                .thenReturn(true);

        HycSyncStatus status = service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0));

        assertEquals(HycSyncStatus.SUCCESS, status);
        HycSaleOutboundPushRequest request = pushed.get();
        assertEquals("HYC-C1", request.customerCode());
        assertEquals(1, request.details().size());
        assertEquals("HYC-G1", request.details().get(0).inventoryCode());
        assertEquals("HYC-W1", request.details().get(0).warehouseCode());
        verify(auditService).recordLog(eq(ENT), eq(HycBizType.SALE_OUTBOUND), eq(HycSyncDirection.LANS_TO_HYC),
                eq("OUT-001"), eq(HycSyncStatus.SUCCESS), anyInt(), any(), any(), any(), anyLong());
    }

    @Test
    void outboundWritebackRejectsGoodsFromAnotherTenant() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, mock(HycClient.class), auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService,
                null, goods -> goods.setEnterpriseId(2), null);
        stubOwnedClaim(auditService);

        // buildPushRequest failures are converted into a FAILED claim by pushSingleOutbound
        assertEquals(HycSyncStatus.FAILED, service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0)));
        ArgumentCaptor<String> error = ArgumentCaptor.forClass(String.class);
        verify(auditService).recordLog(eq(ENT), eq(HycBizType.SALE_OUTBOUND), eq(HycSyncDirection.LANS_TO_HYC),
                eq("OUT-001"), eq(HycSyncStatus.FAILED), anyInt(), any(), any(), error.capture(), anyLong());
        assertTrue(error.getValue().contains("Goods HYC code missing"), error.getValue());
    }

    @Test
    void outboundWritebackRejectsCustomerFromAnotherTenant() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, mock(HycClient.class), auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService,
                customer -> customer.setEnterpriseId(2), null, null);
        stubOwnedClaim(auditService);

        assertEquals(HycSyncStatus.FAILED, service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0)));
        ArgumentCaptor<String> error = ArgumentCaptor.forClass(String.class);
        verify(auditService).recordLog(eq(ENT), eq(HycBizType.SALE_OUTBOUND), eq(HycSyncDirection.LANS_TO_HYC),
                eq("OUT-001"), eq(HycSyncStatus.FAILED), anyInt(), any(), any(), error.capture(), anyLong());
        assertTrue(error.getValue().contains("Customer HYC code missing"), error.getValue());
    }

    @Test
    void outboundWritebackRejectsWarehouseFromAnotherTenant() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, mock(HycClient.class), auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService,
                null, null, warehouse -> warehouse.setEnterpriseId(2));
        stubOwnedClaim(auditService);

        assertEquals(HycSyncStatus.FAILED, service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0)));
        ArgumentCaptor<String> error = ArgumentCaptor.forClass(String.class);
        verify(auditService).recordLog(eq(ENT), eq(HycBizType.SALE_OUTBOUND), eq(HycSyncDirection.LANS_TO_HYC),
                eq("OUT-001"), eq(HycSyncStatus.FAILED), anyInt(), any(), any(), error.capture(), anyLong());
        assertTrue(error.getValue().contains("Warehouse HYC code missing"), error.getValue());
    }

    @Test
    void outboundWritebackRejectsBlankHycCodes() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, mock(HycClient.class), auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService,
                null, goods -> goods.setHycCode("  "), null);
        stubOwnedClaim(auditService);

        assertEquals(HycSyncStatus.FAILED, service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0)));
        ArgumentCaptor<String> error = ArgumentCaptor.forClass(String.class);
        verify(auditService).recordLog(eq(ENT), eq(HycBizType.SALE_OUTBOUND), eq(HycSyncDirection.LANS_TO_HYC),
                eq("OUT-001"), eq(HycSyncStatus.FAILED), anyInt(), any(), any(), error.capture(), anyLong());
        assertTrue(error.getValue().contains("Goods HYC code missing"), error.getValue());
    }

    // ------------------------------------------------------------------
    // 4) If the outbound claim was taken over by another worker, the
    //    write-back must not report SUCCESS.
    // ------------------------------------------------------------------

    @Test
    void outboundWritebackReturnsSkippedWithoutSuccessLogWhenClaimWasTakenOver() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycClient client = mock(HycClient.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, client, auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService, null, null, null);
        when(ordersSaleOutinvService.getOne(any(), eq(false))).thenReturn(outboundFixture());
        when(auditService.tryClaimOutbound(ENT, "OUT-001", 11L)).thenReturn(Optional.of("claim-1"));
        when(client.pushSaleOutbound(eq(SPEC), any())).thenReturn(new HycSaleOutboundAck("bill-1", "HB-001", false));
        when(auditService.completeOutboundClaim(eq(ENT), eq("OUT-001"), eq("claim-1"), eq(11L), any(), eq("HB-001"), any()))
                .thenReturn(false);

        HycSyncStatus status = service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0));

        assertEquals(HycSyncStatus.SKIPPED, status);
        verify(auditService, never()).recordLog(anyInt(), any(), any(), any(), eq(HycSyncStatus.SUCCESS),
                anyInt(), any(), any(), any(), anyLong());
    }

    // ------------------------------------------------------------------
    // 5) Simulated (FAKE) write-back never shares idempotency state with the
    //    real adapter.
    // ------------------------------------------------------------------

    private static final HycConnectionSpec FAKE_SPEC = new HycConnectionSpec(7, "https://hyc.example.com", "book-1", "app-key", "app-secret", HycAdapterMode.FAKE, 10000, 3, null, null, null, "demo", 0L, false);

    @Test
    void fakeWritebackClaimsAndCompletesUnderItsOwnNamespace() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycClient client = mock(HycClient.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, client, auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService, null, null, null);
        when(client.pushSaleOutbound(eq(FAKE_SPEC), any())).thenReturn(new HycSaleOutboundAck("bill-1", "HB-001", false));
        when(auditService.tryClaimOutbound(ENT, "FAKE:OUT-001", 11L)).thenReturn(Optional.of("claim-fake"));
        when(auditService.completeOutboundClaim(eq(ENT), eq("FAKE:OUT-001"), eq("claim-fake"), eq(11L), any(), any(), any()))
                .thenReturn(true);

        assertEquals(HycSyncStatus.SUCCESS, service.retrySingleOutbound(ENT, FAKE_SPEC, TABLE, "OUT-001", new Date(0)));

        // The real adapter's key is never touched by a FAKE run.
        verify(auditService, never()).tryClaimOutbound(ENT, "OUT-001", 11L);
        verify(auditService, never()).completeOutboundClaim(eq(ENT), eq("OUT-001"), any(), any(), any(), any(), any());
    }

    @Test
    void outboundIdempotencyKeySeparatesSimulatedAndRealNamespaces() {
        assertEquals("OUT-001", HycSyncAuditService.outboundIdempotencyKey(HycAdapterMode.REAL, "OUT-001"));
        assertEquals("FAKE:OUT-001", HycSyncAuditService.outboundIdempotencyKey(HycAdapterMode.FAKE, "OUT-001"));
        assertTrue(HycSyncAuditService.isSimulatedKey("FAKE:OUT-001"));
        assertFalse(HycSyncAuditService.isSimulatedKey("OUT-001"));
    }

    @Test
    void realSucceededOutboundKeysExcludeTheSimulatedNamespace() {
        HycSyncIdempotencyMapper idempotencyMapper = mock(HycSyncIdempotencyMapper.class);
        HycSyncAuditService auditService = new HycSyncAuditService(
                idempotencyMapper, mock(HycSyncLogMapper.class), new ObjectMapper());
        HycSyncIdempotency simulated = new HycSyncIdempotency();
        simulated.setExternalKey("FAKE:OUT-001");
        HycSyncIdempotency real = new HycSyncIdempotency();
        real.setExternalKey("OUT-002");
        when(idempotencyMapper.selectList(any())).thenReturn(List.of(simulated, real));

        // A FAKE drill must never be reported as "written back" for the real outbound.
        assertEquals(Set.of("OUT-002"), auditService.listRealSucceededOutboundKeys(ENT));
    }

    @Test
    void staleWorkerSkipsFailureAuditWhenItNoLongerOwnsTheClaim() {
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrdersSaleOutinvService ordersSaleOutinvService = mock(OrdersSaleOutinvService.class);
        OrderItemSaleinvoutService orderItemSaleinvoutService = mock(OrderItemSaleinvoutService.class);
        CustomerService customerService = mock(CustomerService.class);
        GoodsService goodsService = mock(GoodsService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        HycClient client = mock(HycClient.class);
        HycOutboundWritebackService service = writebackService(router, auditService, ordersSaleService,
                ordersSaleOutinvService, orderItemSaleinvoutService, customerService, goodsService, inventoryService);

        stubWritebackFixtures(router, client, auditService, ordersSaleService, ordersSaleOutinvService,
                orderItemSaleinvoutService, customerService, goodsService, inventoryService, null, null, null);
        when(auditService.tryClaimOutbound(ENT, "OUT-001", 11L)).thenReturn(Optional.of("claim-stale"));
        when(client.pushSaleOutbound(eq(SPEC), any())).thenThrow(new HycSyncException("HYC_IO_ERROR", "timeout"));
        // The lease expired: a newer worker owns the row now.
        when(auditService.failOutboundClaim(eq(ENT), eq("OUT-001"), eq("claim-stale"), eq(11L), any(), any()))
                .thenReturn(new FailClaimOutcome(false, 3));

        assertEquals(HycSyncStatus.SKIPPED, service.retrySingleOutbound(ENT, SPEC, TABLE, "OUT-001", new Date(0)));
        verify(auditService, never()).recordLog(anyInt(), any(), any(), any(), eq(HycSyncStatus.FAILED),
                anyInt(), any(), any(), any(), anyLong());
    }

    // ------------------------------------------------------------------
    // 6) Soft-deleted tombstones are revived instead of hitting the unique
    //    key, the idempotency pointer must match the external identity, and a
    //    new synced warehouse gets a collision-free local business code.
    // ------------------------------------------------------------------

    @Test
    void goodsSyncRevivesSoftDeletedTombstoneInsteadOfInserting() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        GoodsService goodsService = mock(GoodsService.class);
        GoodstypeService goodstypeService = mock(GoodstypeService.class);
        UnitService unitService = mock(UnitService.class);
        GoodsUnitService goodsUnitService = mock(GoodsUnitService.class);
        HycExternalLinkMapper link = externalLinkMapper();
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, goodsService,
                mock(SupplierService.class), mock(InventoryService.class), mock(CustomerService.class),
                goodstypeService, unitService, goodsUnitService, mock(DeptService.class),
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class), link);

        runTxInline(txTemplate);
        when(goodsService.getOne(any(), eq(false))).thenReturn(null);
        when(link.findDeletedGoodsId(ENT, "HYC-G1")).thenReturn(5L);
        when(link.restoreDeletedGoods(5L, ENT, "HYC-G1")).thenReturn(1);
        Goods tombstone = new Goods();
        tombstone.setId(5);
        tombstone.setEnterpriseId(ENT);
        tombstone.setCode("HYC-G1");
        tombstone.setHycCode("HYC-G1");
        tombstone.setDeleteStatus(1);
        when(goodsService.getById(5)).thenReturn(tombstone);
        Unit unit = new Unit();
        unit.setId(2);
        when(unitService.getOne(any(), eq(false))).thenReturn(unit);
        when(goodsUnitService.getOne(any(), eq(false))).thenReturn(baseGoodsUnit());

        HycGoodsRecord record = new HycGoodsRecord("HYC-G1", "货品A", null, null, "盒", "糕点",
                List.of("销售"), null, HycRecordStatus.ENABLED, TS, false);

        assertTrue(service.syncSingleGoods(ENT, record, TABLE));

        verify(link).restoreDeletedGoods(5L, ENT, "HYC-G1");
        verify(goodsService, never()).save(any());
        ArgumentCaptor<Goods> updated = ArgumentCaptor.forClass(Goods.class);
        verify(goodsService).updateById(updated.capture());
        assertEquals(5, updated.getValue().getId());
        assertEquals(0, updated.getValue().getDeleteStatus());
        assertEquals("HYC-G1", updated.getValue().getHycCode());
        assertEquals("货品A", updated.getValue().getName());
    }

    @Test
    void supplierSyncRevivesSoftDeletedTombstoneInsteadOfInserting() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        SupplierService supplierService = mock(SupplierService.class);
        SupplierTypeService supplierTypeService = mock(SupplierTypeService.class);
        HycExternalLinkMapper link = externalLinkMapper();
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                supplierService, mock(InventoryService.class), mock(CustomerService.class), mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), mock(DeptService.class),
                supplierTypeService, mock(CustomerTypeService.class), mock(SettleCustomerService.class), link);

        runTxInline(txTemplate);
        when(supplierService.getOne(any(), eq(false))).thenReturn(null);
        when(link.findDeletedSupplierId(ENT, "HYC-S1")).thenReturn(12L);
        when(link.restoreDeletedSupplier(12L, ENT, "HYC-S1")).thenReturn(1);
        Supplier tombstone = new Supplier();
        tombstone.setId(12);
        tombstone.setEnterpriseId(ENT);
        tombstone.setHycCode("HYC-S1");
        tombstone.setDeleteStatus(1);
        when(supplierService.getById(12)).thenReturn(tombstone);
        SupplierTypes supplierType = new SupplierTypes();
        supplierType.setId(4);
        supplierType.setPath("4");
        when(supplierTypeService.getOne(any(), eq(false))).thenReturn(supplierType);

        HycSupplierRecord record = new HycSupplierRecord("HYC-S1", "供应商A", "总部供应商",
                "张三", "138", "地址", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleSupplier(ENT, record, TABLE));

        verify(supplierService, never()).save(any());
        ArgumentCaptor<Supplier> updated = ArgumentCaptor.forClass(Supplier.class);
        verify(supplierService).updateById(updated.capture());
        assertEquals(12, updated.getValue().getId());
        assertEquals(0, updated.getValue().getDeleteStatus());
        assertEquals("HYC-S1", updated.getValue().getHycCode());
    }

    @Test
    void idempotencyPointerBoundToAnotherHycCodeIsNotReused() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        GoodsService goodsService = mock(GoodsService.class);
        GoodsUnitService goodsUnitService = mock(GoodsUnitService.class);
        UnitService unitService = mock(UnitService.class);
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, goodsService,
                mock(SupplierService.class), mock(InventoryService.class), mock(CustomerService.class),
                mock(GoodstypeService.class), unitService, goodsUnitService, mock(DeptService.class),
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class));

        runTxInline(txTemplate);
        Unit unit = new Unit();
        unit.setId(2);
        when(unitService.getOne(any(), eq(false))).thenReturn(unit);
        when(goodsUnitService.getOne(any(), eq(false))).thenReturn(baseGoodsUnit());
        HycSyncIdempotency pointer = new HycSyncIdempotency();
        pointer.setLansId(9L);
        when(auditService.findIdempotency(ENT, HycBizType.GOODS, "HYC-G1")).thenReturn(Optional.of(pointer));
        Goods foreign = new Goods();
        foreign.setId(9);
        foreign.setEnterpriseId(ENT);
        foreign.setHycCode("HYC-OTHER");
        when(goodsService.getById(9)).thenReturn(foreign);
        when(goodsService.getOne(any(), eq(false))).thenReturn(null);
        when(goodsService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Goods.class).setId(77);
            return true;
        });

        HycGoodsRecord record = new HycGoodsRecord("HYC-G1", "货品A", null, null, "盒", "糕点",
                List.of("销售"), null, HycRecordStatus.ENABLED, TS, false);

        assertTrue(service.syncSingleGoods(ENT, record, TABLE));

        // The row bound to HYC-OTHER is left alone; a new row carries HYC-G1.
        verify(goodsService, never()).updateById(any());
        ArgumentCaptor<Goods> saved = ArgumentCaptor.forClass(Goods.class);
        verify(goodsService).save(saved.capture());
        assertEquals("HYC-G1", saved.getValue().getHycCode());
        assertEquals("HYC-OTHER", foreign.getHycCode());
    }

    @Test
    void newWarehouseGetsCollisionFreeLocalCodeWhenNativeWarehouseOwnsTheHyccode() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        InventoryService inventoryService = mock(InventoryService.class);
        DeptService deptService = mock(DeptService.class);
        HycExternalLinkMapper link = externalLinkMapper();
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                mock(SupplierService.class), inventoryService, mock(CustomerService.class), mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), deptService,
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class), link);

        runTxInline(txTemplate);
        when(inventoryService.getOne(any(), eq(false))).thenReturn(null);
        when(inventoryService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Inventory.class).setId(13);
            return true;
        });
        Dept dept = new Dept();
        dept.setId(3);
        when(deptService.getOne(any(), eq(false))).thenReturn(dept);
        // A native warehouse already owns code "HYC-W1"; the "-HYC" variant is free.
        when(link.countWarehouseCodeConflicts(ENT, "HYC-W1", "HYC-W1")).thenReturn(1);
        when(link.countWarehouseCodeConflicts(ENT, "HYC-W1-HYC", "HYC-W1")).thenReturn(0);

        HycWarehouseRecord record = new HycWarehouseRecord("HYC-W1", "仓库A", "加工中心(门店仓库)",
                "李四", "139", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleWarehouse(ENT, record, TABLE));

        ArgumentCaptor<Inventory> saved = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryService).save(saved.capture());
        assertEquals("HYC-W1", saved.getValue().getHycCode(), "hycCode always stores the HYC code");
        assertEquals("HYC-W1-HYC", saved.getValue().getCode(), "local code avoids the native warehouse code");
    }

    @Test
    void warehouseCodeAllocationWalksTheSuffixesUntilOneIsFree() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        InventoryService inventoryService = mock(InventoryService.class);
        DeptService deptService = mock(DeptService.class);
        HycExternalLinkMapper link = externalLinkMapper();
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                mock(SupplierService.class), inventoryService, mock(CustomerService.class), mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), deptService,
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class), link);

        runTxInline(txTemplate);
        when(inventoryService.getOne(any(), eq(false))).thenReturn(null);
        when(inventoryService.save(any())).thenAnswer(inv -> {
            inv.getArgument(0, Inventory.class).setId(13);
            return true;
        });
        Dept dept = new Dept();
        dept.setId(3);
        when(deptService.getOne(any(), eq(false))).thenReturn(dept);
        when(link.countWarehouseCodeConflicts(ENT, "HYC-W1", "HYC-W1")).thenReturn(1);
        when(link.countWarehouseCodeConflicts(ENT, "HYC-W1-HYC", "HYC-W1")).thenReturn(2);
        when(link.countWarehouseCodeConflicts(ENT, "HYC-W1-HYC-2", "HYC-W1")).thenReturn(0);

        HycWarehouseRecord record = new HycWarehouseRecord("HYC-W1", "仓库A", "加工中心(门店仓库)",
                "李四", "139", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleWarehouse(ENT, record, TABLE));

        ArgumentCaptor<Inventory> saved = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryService).save(saved.capture());
        assertEquals("HYC-W1-HYC-2", saved.getValue().getCode());
    }

    @Test
    void existingSyncedWarehouseKeepsItsLocalCodeAcrossSyncs() {
        TransactionTemplate txTemplate = mock(TransactionTemplate.class);
        InventoryService inventoryService = mock(InventoryService.class);
        DeptService deptService = mock(DeptService.class);
        HycExternalLinkMapper link = externalLinkMapper();
        HycSyncAuditService auditService = auditMock();
        HycMasterDataSyncService service = masterDataService(auditService, txTemplate, mock(GoodsService.class),
                mock(SupplierService.class), inventoryService, mock(CustomerService.class), mock(GoodstypeService.class),
                mock(UnitService.class), mock(GoodsUnitService.class), deptService,
                mock(SupplierTypeService.class), mock(CustomerTypeService.class), mock(SettleCustomerService.class), link);

        runTxInline(txTemplate);
        Inventory existing = new Inventory();
        existing.setId(13);
        existing.setEnterpriseId(ENT);
        existing.setCode("HYC-W1-HYC");
        existing.setHycCode("HYC-W1");
        when(inventoryService.getOne(any(), eq(false))).thenReturn(existing);
        Dept dept = new Dept();
        dept.setId(3);
        when(deptService.getOne(any(), eq(false))).thenReturn(dept);

        HycWarehouseRecord record = new HycWarehouseRecord("HYC-W1", "仓库A改名", "加工中心(门店仓库)",
                "李四", "139", HycRecordStatus.ENABLED, TS);

        assertTrue(service.syncSingleWarehouse(ENT, record, TABLE));

        ArgumentCaptor<Inventory> updated = ArgumentCaptor.forClass(Inventory.class);
        verify(inventoryService).updateById(updated.capture());
        assertEquals("HYC-W1-HYC", updated.getValue().getCode());
        assertEquals("HYC-W1", updated.getValue().getHycCode());
        verify(link, never()).countWarehouseCodeConflicts(anyInt(), anyString(), anyString());
    }

    // ------------------------------------------------------------------
    // 7) Sales-order reconcile compares lines by goods hycCode.
    // ------------------------------------------------------------------

    @Test
    void reconcileComparesOrderLinesByGoodsHycCodeNotLocalCode() {
        HycReconcileService service = reconcileServiceForOrderLines(goodsFixture(7, "LOCAL-ALT", "HYC-G001"));
        HycReconcileReport report = service.reconcile(ENT);

        EntityReconcileDiff diff = report.entities().get(4);
        assertEquals("SALE_ORDER", diff.entityType());
        assertEquals(List.of(), diff.fieldMismatches(), "a renamed local goods code is not a line mismatch");
        assertTrue(diff.isBalanced());
    }

    @Test
    void reconcileFlagsOrderLinesWhoseGoodsLostTheirExternalIdentity() {
        HycReconcileService service = reconcileServiceForOrderLines(goodsFixture(7, "LOCAL-ALT", null));
        HycReconcileReport report = service.reconcile(ENT);

        EntityReconcileDiff diff = report.entities().get(4);
        assertFalse(diff.isBalanced());
        FieldMismatch lines = diff.fieldMismatches().stream().filter(m -> "lines".equals(m.field())).findFirst().orElseThrow();
        assertTrue(lines.lansValue().contains("missing-hycCode:goodsId=7"), lines.lansValue());
    }

    private static Goods goodsFixture(int id, String localCode, String hycCode) {
        Goods goods = new Goods();
        goods.setId(id);
        goods.setEnterpriseId(ENT);
        goods.setCode(localCode);
        goods.setHycCode(hycCode);
        return goods;
    }

    private HycReconcileService reconcileServiceForOrderLines(Goods lineGoods) {
        HycConfigService configService = mock(HycConfigService.class);
        HycClientRouter router = mock(HycClientRouter.class);
        HycMasterDataSyncService masterDataSyncService = mock(HycMasterDataSyncService.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        GoodsService goodsService = mock(GoodsService.class);
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrderItemSaleService orderItemSaleService = mock(OrderItemSaleService.class);
        HycReconcileService service = new HycReconcileService(
                configService, router, masterDataSyncService, auditService, goodsService,
                mock(SupplierService.class), mock(InventoryService.class), mock(CustomerService.class),
                ordersSaleService, orderItemSaleService, mock(OrdersSaleOutinvService.class));

        when(configService.requireConfigEntity(ENT)).thenReturn(new HycSyncConfig());
        when(configService.toConnectionSpec(any())).thenReturn(SPEC);
        when(configService.loadMappingTable(ENT)).thenReturn(TABLE);
        HycClient client = mock(HycClient.class);
        when(router.route(any())).thenReturn(client);
        when(client.fetchGoods(eq(SPEC), any())).thenReturn(page(List.of()));
        when(client.fetchSuppliers(eq(SPEC), any())).thenReturn(page(List.of()));
        when(client.fetchWarehouses(eq(SPEC), any())).thenReturn(page(List.of()));
        when(client.fetchCustomers(eq(SPEC), any())).thenReturn(page(List.of()));
        when(masterDataSyncService.fetchAllPages(eq(SPEC), isNull(), anyInt(), any())).thenAnswer(inv -> {
            BiFunction<HycConnectionSpec, HycPageRequest, HycPage<Object>> fetcher = inv.getArgument(3);
            return fetcher.apply(SPEC, HycPageRequest.of(1, 50, null)).list();
        });
        HycSaleOrderRecord order = new HycSaleOrderRecord("HYC-ORD-1", "HYC-SO-1", "AUDITED", "HYC-C1", "HYC-W1",
                LocalDate.of(2026, 12, 18), LocalDate.of(2026, 12, 19), null, TS,
                List.of(new HycSaleOrderDetailRecord(1, "HYC-G001", "盒", new BigDecimal("10"),
                        new BigDecimal("68.00"), new BigDecimal("680.00"), null, null, null, false)));
        when(client.fetchSaleOrders(eq(SPEC), any())).thenReturn(page(List.of(order)));
        OrdersSale lans = new OrdersSale();
        lans.setId(100L);
        lans.setEnterpriseId(ENT);
        lans.setHycOrderCode("HYC-SO-1");
        lans.setHycOrderId("HYC-ORD-1");
        lans.setSum(new BigDecimal("680.00"));
        lans.setCountTotal(1L);
        when(ordersSaleService.list(ArgumentMatchers.<Wrapper<OrdersSale>>any())).thenReturn(new ArrayList<>(List.of(lans)));
        OrderItemSale item = new OrderItemSale();
        item.setOrderId(100L);
        item.setGoodsId(7);
        item.setOrderCount(new BigDecimal("10"));
        item.setItemSum(new BigDecimal("680.00"));
        when(orderItemSaleService.list(ArgumentMatchers.<Wrapper<OrderItemSale>>any())).thenReturn(List.of(item));
        when(goodsService.listByIds(any())).thenReturn(List.of(lineGoods));
        return service;
    }

    // ------------------------------------------------------------------
    // 8) hycCode is read-only for native JSON input on the four master beans.
    // ------------------------------------------------------------------

    @Test
    void hycCodeIsReadOnlyForNativeJsonInput() throws Exception {
        ObjectMapper mapper = Jackson2ObjectMapperBuilder.json().build();
        String injected = "\"hycCode\":\"INJECTED\"";
        assertNull(mapper.readValue("{\"code\":\"A\"," + injected + "}", Goods.class).getHycCode());
        assertNull(mapper.readValue("{\"code\":\"A\"," + injected + "}", Supplier.class).getHycCode());
        assertNull(mapper.readValue("{\"code\":\"A\"," + injected + "}", Inventory.class).getHycCode());
        assertNull(mapper.readValue("{\"code\":\"A\"," + injected + "}", Customer.class).getHycCode());
        // The identity is still returned to clients.
        Goods goods = new Goods();
        goods.setHycCode("HYC-G1");
        goods.setTaxrate("13");
        assertTrue(mapper.writeValueAsString(goods).contains("\"hycCode\":\"HYC-G1\""));
    }
}
