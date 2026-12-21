package com.lans.scm.hycsync;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lans.scm.bean.Dept;
import com.lans.scm.bean.OrdersSaleOutinv;
import com.lans.scm.bean.Inventory;
import com.lans.scm.bean.OrderItemSale;
import com.lans.scm.bean.OrdersSale;
import com.lans.scm.common.OrderExecuteState;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.boundary.HycPayloadParser;
import com.lans.scm.hycsync.entity.HycSyncIdempotency;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.model.HycBizType;
import com.lans.scm.hycsync.model.HycSaleOrderRecord;
import com.lans.scm.hycsync.mapping.MappedModels.MappedSaleOrder;
import com.lans.scm.hycsync.mapping.MappedModels.CustomerRef;
import com.lans.scm.hycsync.mapping.MappedModels.GoodsRef;
import com.lans.scm.hycsync.mapping.MappedModels.MappedSaleOrderItem;
import com.lans.scm.hycsync.mapping.MappedModels.WarehouseRef;
import com.lans.scm.hycsync.model.HycSyncStatus;
import com.lans.scm.hycsync.service.HycSaleOrderPersistenceService;
import com.lans.scm.hycsync.service.HycSyncAuditService;
import com.lans.scm.service.DeptService;
import com.lans.scm.service.InventoryService;
import com.lans.scm.service.OrderItemSaleService;
import com.lans.scm.service.OrdersSaleOutinvService;
import com.lans.scm.service.OrdersSaleService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HycSaleOrderHardeningTest {
    private static final int ENTERPRISE_ID = 30;
    private static final long ORDER_ID = 9001L;
    private static final int WAREHOUSE_ID = 502;
    private static final int DEPT_ID = 301;
    private static final LocalDate ORDER_DATE = LocalDate.of(2026, 12, 18);
    // createTime of an imported order is noon (Asia/Shanghai) of the order date,
    // so the existing closed-interval sales list never leaks it into the
    // previous day.
    private static final Date ORDER_DATE_AS_DATE = Date.from(
            ORDER_DATE.atTime(12, 0).atZone(ZoneId.of("Asia/Shanghai")).toInstant()
    );

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, OrdersSale.class);
        TableInfoHelper.initTableInfo(assistant, OrderItemSale.class);
        TableInfoHelper.initTableInfo(assistant, OrdersSaleOutinv.class);
    }

    @Mock
    private OrdersSaleService ordersSaleService;
    @Mock
    private OrderItemSaleService orderItemSaleService;
    @Mock
    private HycSyncAuditService auditService;
    @Mock
    private OrdersSaleOutinvService ordersSaleOutinvService;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private DeptService deptService;

    @Captor
    private ArgumentCaptor<Wrapper<OrdersSale>> headUpdateCaptor;
    @Captor
    private ArgumentCaptor<OrdersSale> orderCaptor;
    @Captor
    private ArgumentCaptor<List<OrderItemSale>> itemListCaptor;

    private final HycPayloadParser parser = new HycPayloadParser(new ObjectMapper());

    // ------------------------------------------------------------------
    // Downstream lock: inventoryZyIds pre-allocation
    // ------------------------------------------------------------------
    @Test
    void skipsWhenItemHoldsInventoryZyAllocation() {
        OrdersSale existing = cleanExistingOrder();
        OrderItemSale locked = cleanExistingItem(55L, 2001);
        locked.setInventoryZyIds("777");
        stubExisting(existing, List.of(locked));

        HycSaleOrderPersistenceService.PersistOutcome outcome =
                service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("777-check"), "hash-1");

        assertEquals(HycSyncStatus.SKIPPED, outcome.status());
        assertTrue(outcome.reason().startsWith("DOWNSTREAM_LOCKED"));
        verify(ordersSaleService, never()).update(any(Wrapper.class));
        verify(ordersSaleService, never()).updateById(any(OrdersSale.class));
    }

    // ------------------------------------------------------------------
    // Downstream lock: outbound bill already generated (outInvTotalCount == 0)
    // ------------------------------------------------------------------
    @Test
    void skipsWhenOutboundBillExistsEvenWithoutOutInvCount() {
        OrdersSale existing = cleanExistingOrder();
        stubExisting(existing, List.of(cleanExistingItem(55L, 2001)));
        when(ordersSaleOutinvService.count(any())).thenReturn(1L);

        HycSaleOrderPersistenceService.PersistOutcome outcome =
                service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("outinv-check"), "hash-2");

        assertEquals(HycSyncStatus.SKIPPED, outcome.status());
        assertTrue(outcome.reason().startsWith("DOWNSTREAM_LOCKED"));
        verify(ordersSaleService, never()).update(any(Wrapper.class));
        verify(ordersSaleService, never()).updateById(any(OrdersSale.class));
    }

    // ------------------------------------------------------------------
    // Create: mdId/mdName populated and createTime forced to orderDate
    // ------------------------------------------------------------------
    @Test
    void createWritesMdIdMdNameAndForcesCreateTimeToOrderDate() {
        stubWarehouseAndDept();
        when(ordersSaleService.save(any(OrdersSale.class))).thenAnswer(inv -> {
            OrdersSale saving = inv.getArgument(0);
            saving.setId(ORDER_ID);
            return true;
        });

        HycSaleOrderPersistenceService.PersistOutcome outcome =
                service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("create-check"), "hash-3");

        assertEquals(HycSyncStatus.SUCCESS, outcome.status());

        verify(ordersSaleService).save(orderCaptor.capture());
        OrdersSale saved = orderCaptor.getValue();
        assertEquals(DEPT_ID, saved.getMdId());
        assertEquals("门店一部", saved.getMdName());

        verify(ordersSaleService).update(headUpdateCaptor.capture());
        LambdaUpdateWrapper<OrdersSale> wrapper = asLambdaUpdate(headUpdateCaptor.getValue());
        assertTrue(wrapper.getSqlSet().contains("createTime"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(ORDER_DATE_AS_DATE));
        assertEquals(ORDER_DATE_AS_DATE, outcome.order().getCreateTime());

        verify(orderItemSaleService).saveBatch(itemListCaptor.capture());
        List<OrderItemSale> inserted = itemListCaptor.getValue();
        assertEquals(1, inserted.size());
        assertEquals(DEPT_ID, inserted.get(0).getMdId());
    }

    // ------------------------------------------------------------------
    // Update: cleared deliveryDate/ps reach the database and matched item
    // IDs are reused in place (no delete + recreate)
    // ------------------------------------------------------------------
    @Test
    void updateClearsNullDeliveryDateAndPsAndReusesMatchedItemIds() {
        OrdersSale existing = cleanExistingOrder();
        existing.setDeliveryDate(ORDER_DATE_AS_DATE);
        existing.setPs("旧备注");
        OrderItemSale matched = cleanExistingItem(55L, 2001);
        stubExisting(existing, List.of(matched));
        when(ordersSaleOutinvService.count(any())).thenReturn(0L);
        stubWarehouseAndDept();

        MappedSaleOrder mapped = mappedOrder("update-check");
        HycSaleOrderPersistenceService.PersistOutcome outcome =
                service().upsertOrderAndItems(ENTERPRISE_ID, mapped, "hash-4");

        assertEquals(HycSyncStatus.SUCCESS, outcome.status());

        verify(ordersSaleService).update(headUpdateCaptor.capture());
        LambdaUpdateWrapper<OrdersSale> wrapper = asLambdaUpdate(headUpdateCaptor.getValue());
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("deliveryDate"));
        assertTrue(sqlSet.contains("ps"));
        assertTrue(sqlSet.contains("mdId"));
        assertTrue(sqlSet.contains("mdName"));
        assertTrue(wrapper.getParamNameValuePairs().containsValue(null));

        assertEquals(ORDER_DATE_AS_DATE, outcome.order().getCreateTime());
        assertNull(outcome.order().getDeliveryDate());
        assertNull(outcome.order().getPs());
        assertEquals(DEPT_ID, outcome.order().getMdId());
        assertEquals("门店一部", outcome.order().getMdName());

        verify(orderItemSaleService).updateBatchById(itemListCaptor.capture());
        List<OrderItemSale> updated = itemListCaptor.getValue();
        assertEquals(1, updated.size());
        assertEquals(55L, updated.get(0).getId());
        assertEquals(DEPT_ID, updated.get(0).getMdId());
        verify(orderItemSaleService, never()).saveBatch(any());
        verify(orderItemSaleService, never()).removeByIds(any());
    }

    // ------------------------------------------------------------------
    // Parser: exact integer and pagination bounds
    // ------------------------------------------------------------------
    @Test
    void parserRejectsFractionalLineNo() {
        assertLineNoRejected("1.5", "must be an integer");
    }

    @Test
    void parserRejectsOverflowingLineNo() {
        assertLineNoRejected("-4294967295", "out of range");
    }

    @Test
    void parserRejectsZeroLineNo() {
        assertLineNoRejected("0", "must be > 0");
    }

    @Test
    void parserRejectsZeroPageIndex() {
        HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                () -> parser.parseSaleOrdersPage(paginationEnvelope(0, 50, 0)));
        assertEquals("INVALID_NUMBER", ex.getCode());
        assertTrue(ex.getMessage().contains("pageIndex"));
    }

    @Test
    void parserRejectsZeroPageSize() {
        HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                () -> parser.parseSaleOrdersPage(paginationEnvelope(1, 0, 0)));
        assertEquals("INVALID_NUMBER", ex.getCode());
        assertTrue(ex.getMessage().contains("pageSize"));
    }

    @Test
    void parserRejectsNegativeTotalCount() {
        HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                () -> parser.parseSaleOrdersPage(paginationEnvelope(1, 50, -1)));
        assertEquals("INVALID_NUMBER", ex.getCode());
        assertTrue(ex.getMessage().contains("totalCount"));
    }


    // ------------------------------------------------------------------
    // Tenant safety: the warehouse department must exist, belong to the same
    // tenant and not be deleted, otherwise the order is not persisted.
    // ------------------------------------------------------------------
    @Test
    void rejectsDepartmentBelongingToAnotherTenant() {
        OrdersSale existing = cleanExistingOrder();
        stubExisting(existing, List.of());
        when(ordersSaleOutinvService.count(any())).thenReturn(0L);
        Inventory warehouse = new Inventory();
        warehouse.setId(WAREHOUSE_ID);
        warehouse.setEnterpriseId(ENTERPRISE_ID);
        warehouse.setDeptId(777);
        when(inventoryService.getById(any())).thenReturn(warehouse);
        Dept foreign = new Dept();
        foreign.setId(777);
        foreign.setEnterpriseId(99);
        foreign.setDeptName("旁观总部");
        when(deptService.getById(any())).thenReturn(foreign);

        HycSyncException ex = assertThrows(HycSyncException.class,
                () -> service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("tenant-check"), "hash"));

        assertEquals("INVALID_WAREHOUSE_DEPT", ex.getCode());
        verify(ordersSaleService, never()).save(any());
        verify(ordersSaleService, never()).updateById(any(OrdersSale.class));
        verify(ordersSaleService, never()).update(any(Wrapper.class));
    }

    @Test
    void rejectsMissingOrDeletedDepartment() {
        stubWarehouseAndDept();
        when(deptService.getById(any())).thenReturn(null);
        HycSyncException missing = assertThrows(HycSyncException.class,
                () -> service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("missing-dept"), "hash"));
        assertEquals("INVALID_WAREHOUSE_DEPT", missing.getCode());

        Dept deleted = ownTenantDept();
        deleted.setDeleteStatus(1);
        when(deptService.getById(any())).thenReturn(deleted);
        HycSyncException removed = assertThrows(HycSyncException.class,
                () -> service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("deleted-dept"), "hash"));
        assertEquals("INVALID_WAREHOUSE_DEPT", removed.getCode());
        verify(ordersSaleService, never()).save(any());
    }

    // ------------------------------------------------------------------
    // Effective content hash: the mapped result and the resolved department
    // are part of it, and a forced refresh bypasses the unchanged shortcut.
    // Downstream locking still wins over every refresh.
    // ------------------------------------------------------------------
    @Test
    void unchangedEffectiveHashSkipsButMappingChangeOrForcedRefreshRewrites() {
        // Run 1: first import stores the effective hash.
        OrdersSaleService ordersSaleService = mock(OrdersSaleService.class);
        OrderItemSaleService orderItemSaleService = mock(OrderItemSaleService.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        OrdersSaleOutinvService outinvService = mock(OrdersSaleOutinvService.class);
        InventoryService inventoryService = mock(InventoryService.class);
        DeptService deptService = mock(DeptService.class);
        when(auditService.payloadHash(any())).thenAnswer(inv -> sha256(String.valueOf((Object) inv.getArgument(0))));
        when(auditService.findIdempotency(anyInt(), any(), anyString())).thenReturn(Optional.empty());
        when(outinvService.count(any())).thenReturn(0L);
        when(inventoryService.getById(any())).thenReturn(ownTenantWarehouse());
        when(deptService.getById(any())).thenReturn(ownTenantDept());
        HycSaleOrderPersistenceService service = new HycSaleOrderPersistenceService(
                ordersSaleService, orderItemSaleService, auditService, outinvService, inventoryService, deptService);

        OrdersSale existing = cleanExistingOrder();
        when(ordersSaleService.getOne(any(), anyBoolean())).thenReturn(existing);
        when(orderItemSaleService.list(any(LambdaQueryWrapper.class))).thenReturn(List.of(cleanExistingItem(55L, 2001)));

        HycSaleOrderPersistenceService.PersistOutcome first =
                service.upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("hash-check"), "raw-hash");
        assertEquals(HycSyncStatus.SUCCESS, first.status());
        assertNull(first.reason(), "first run rewrites because no idempotency state exists yet");
        ArgumentCaptor<String> storedHash = ArgumentCaptor.forClass(String.class);
        verify(auditService).upsertIdempotency(eq(ENTERPRISE_ID), eq(HycBizType.SALE_ORDER), anyString(), any(), any(),
                storedHash.capture(), eq(HycSyncStatus.SUCCESS), any(), eq(false));
        assertNotNull(storedHash.getValue());
        verify(ordersSaleService).updateById(any(OrdersSale.class));

        // Run 2: same raw payload, same mapping, same department -> UNCHANGED.
        HycSyncIdempotency stored = new HycSyncIdempotency();
        stored.setStatus(HycSyncStatus.SUCCESS.name());
        stored.setPayloadHash(storedHash.getValue());
        when(auditService.findIdempotency(anyInt(), any(), anyString())).thenReturn(Optional.of(stored));
        when(ordersSaleService.getOne(any(), anyBoolean())).thenReturn(cleanExistingOrder());
        HycSaleOrderPersistenceService.PersistOutcome unchanged =
                service.upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("hash-check"), "raw-hash");
        assertEquals("UNCHANGED", unchanged.reason());
        verify(ordersSaleService, times(1)).updateById(any(OrdersSale.class));

        // Run 3: same raw payload but the unit mapping result changed -> rewritten.
        when(ordersSaleService.getOne(any(), anyBoolean())).thenReturn(cleanExistingOrder());
        HycSaleOrderPersistenceService.PersistOutcome remapped = service.upsertOrderAndItems(
                ENTERPRISE_ID, mappedOrderWithUnit("hash-check", "箱"), "raw-hash");
        assertEquals(HycSyncStatus.SUCCESS, remapped.status());
        assertNull(remapped.reason());
        verify(ordersSaleService, times(2)).updateById(any(OrdersSale.class));

        // Run 4: unchanged content but the department behind the warehouse changed -> rewritten.
        when(ordersSaleService.getOne(any(), anyBoolean())).thenReturn(cleanExistingOrder());
        Dept renamed = ownTenantDept();
        renamed.setDeptName("门店二部");
        when(deptService.getById(any())).thenReturn(renamed);
        HycSaleOrderPersistenceService.PersistOutcome redept = service.upsertOrderAndItems(
                ENTERPRISE_ID, mappedOrder("hash-check"), "raw-hash");
        assertNull(redept.reason(), "a department change must refresh the order");
        assertEquals("门店二部", redept.order().getMdName());
        verify(ordersSaleService, times(3)).updateById(any(OrdersSale.class));

        // Run 5: same content, same hash, but a forced (full) refresh -> rewritten.
        when(ordersSaleService.getOne(any(), anyBoolean())).thenReturn(cleanExistingOrder());
        HycSaleOrderPersistenceService.PersistOutcome forced = service.upsertOrderAndItems(
                ENTERPRISE_ID, mappedOrder("hash-check"), "raw-hash", true);
        assertNull(forced.reason(), "full sync must refresh an unlocked order");
        verify(ordersSaleService, times(4)).updateById(any(OrdersSale.class));
    }

    @Test
    void forcedRefreshStillHonoursDownstreamLock() {
        OrdersSale existing = cleanExistingOrder();
        existing.setSaleMrpId(1L);
        stubExisting(existing, List.of());

        HycSaleOrderPersistenceService.PersistOutcome outcome =
                service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("locked-force"), "hash", true);

        assertEquals(HycSyncStatus.SKIPPED, outcome.status());
        verify(ordersSaleService, never()).updateById(any(OrdersSale.class));
        verify(ordersSaleService, never()).update(any(Wrapper.class));
    }

    private Inventory ownTenantWarehouse() {
        Inventory warehouse = new Inventory();
        warehouse.setId(WAREHOUSE_ID);
        warehouse.setEnterpriseId(ENTERPRISE_ID);
        warehouse.setDeptId(DEPT_ID);
        return warehouse;
    }

    private static String sha256(String value) {
        try {
            return java.util.HexFormat.of().formatHex(
                    java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private MappedSaleOrder mappedOrderWithUnit(String hycOrderCode, String unit) {
        MappedSaleOrder base = mappedOrder(hycOrderCode);
        MappedSaleOrderItem line = base.items().get(0);
        MappedSaleOrderItem remapped = new MappedSaleOrderItem(
                line.lineNo(), line.goodsId(), line.goodsCode(), line.goodsName(), line.goodsSpec(), unit,
                line.materialTypes(), line.saleType(), line.sn(), line.orderCount(), line.price(), line.itemSum(),
                line.purchaseState(), line.processState(), line.outInvTotalCount(), line.outInvClosed(), line.deliveryDate()
        );
        return new MappedSaleOrder(base.orderSource(), base.hycOrderId(), base.hycOrderCode(), base.code(),
                base.customerId(), base.customerCode(), base.customerName(), base.settleCustomerId(),
                base.settleCustomerName(), base.custTypeId(), base.linkman(), base.linkphone(), base.customerAddress(),
                base.warehouseId(), base.warehouseCode(), base.orderDate(), base.deliveryDate(), base.ps(),
                base.materialTypes(), base.count(), base.countBcp(), base.countGift(), base.countTotal(), base.sum(),
                base.executeState(), base.allToChuku(), List.of(remapped));
    }

    // ------------------------------------------------------------------
    // Order date convention: noon of the order date, never midnight.
    // ------------------------------------------------------------------
    @Test
    void createTimeIsStoredAtNoonOfTheOrderDate() {
        stubWarehouseAndDept();
        when(ordersSaleService.save(any(OrdersSale.class))).thenAnswer(inv -> {
            inv.getArgument(0, OrdersSale.class).setId(ORDER_ID);
            return true;
        });

        service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("noon-check"), "hash");

        verify(ordersSaleService).update(headUpdateCaptor.capture());
        LambdaUpdateWrapper<OrdersSale> wrapper = asLambdaUpdate(headUpdateCaptor.getValue());
        Date written = (Date) wrapper.getParamNameValuePairs().values().stream()
                .filter(Date.class::isInstance).findFirst().orElseThrow();
        assertEquals(LocalDateTime.of(2026, 12, 18, 12, 0),
                written.toInstant().atZone(ZoneId.of("Asia/Shanghai")).toLocalDateTime());
    }

    // ------------------------------------------------------------------
    // Null delivery date: parser -> mapper -> persistence keeps null and an
    // update clears the nullable item fields explicitly.
    // ------------------------------------------------------------------
    @Test
    void mapperKeepsMissingUpstreamDeliveryDateNullEndToEnd() throws IOException {
        MappedSaleOrder fromCassette = mapCassetteOrder(loadCassette());
        assertEquals(LocalDate.of(2026, 12, 19), fromCassette.deliveryDate());
        assertEquals(LocalDate.of(2026, 12, 19), fromCassette.items().get(0).deliveryDate());

        String withoutDeliveryDate = loadCassette().replace("\"deliveryDate\": \"2026-12-19\"", "\"deliveryDate\": null");
        MappedSaleOrder cleared = mapCassetteOrder(withoutDeliveryDate);
        assertNull(cleared.deliveryDate(), "a removed upstream deliveryDate stays null (never the order date)");
        assertNull(cleared.items().get(0).deliveryDate());
        assertEquals(LocalDate.of(2026, 12, 18), cleared.orderDate());
    }

    @Test
    void nullDeliveryDateFromMapperReachesNewOrderAndItems() throws IOException {
        String withoutDeliveryDate = loadCassette().replace("\"deliveryDate\": \"2026-12-19\"", "\"deliveryDate\": null");
        MappedSaleOrder cleared = mapCassetteOrder(withoutDeliveryDate);
        stubWarehouseAndDept();
        when(ordersSaleService.save(any(OrdersSale.class))).thenAnswer(inv -> {
            inv.getArgument(0, OrdersSale.class).setId(ORDER_ID);
            return true;
        });

        HycSaleOrderPersistenceService.PersistOutcome outcome =
                service().upsertOrderAndItems(ENTERPRISE_ID, cleared, "hash");

        assertEquals(HycSyncStatus.SUCCESS, outcome.status());
        verify(ordersSaleService).save(orderCaptor.capture());
        assertNull(orderCaptor.getValue().getDeliveryDate());
        verify(orderItemSaleService).saveBatch(itemListCaptor.capture());
        for (OrderItemSale item : itemListCaptor.getValue()) {
            assertNull(item.getDeliveryDate());
            assertEquals(DEPT_ID, item.getMdId());
        }
    }

    @Test
    void updateWritesNullableItemFieldsExplicitlyIncludingNull() {
        OrdersSale existing = cleanExistingOrder();
        OrderItemSale matched = cleanExistingItem(55L, 2001);
        matched.setDeliveryDate(ORDER_DATE_AS_DATE);
        matched.setPurchaseState("未采购");
        matched.setProcessState("未生产");
        stubExisting(existing, List.of(matched));
        when(ordersSaleOutinvService.count(any())).thenReturn(0L);
        stubWarehouseAndDept();

        service().upsertOrderAndItems(ENTERPRISE_ID, mappedOrder("nullable-items"), "hash");

        ArgumentCaptor<Wrapper<OrderItemSale>> itemUpdate = ArgumentCaptor.forClass(Wrapper.class);
        verify(orderItemSaleService).update(itemUpdate.capture());
        LambdaUpdateWrapper<OrderItemSale> wrapper = (LambdaUpdateWrapper<OrderItemSale>) itemUpdate.getValue();
        String sqlSet = wrapper.getSqlSet();
        assertTrue(sqlSet.contains("deliveryDate"), sqlSet);
        assertTrue(sqlSet.contains("purchaseState"), sqlSet);
        assertTrue(sqlSet.contains("processState"), sqlSet);
        assertTrue(wrapper.getParamNameValuePairs().containsValue(null), "null must be written, not skipped");
    }

    private String loadCassette() throws IOException {
        try (InputStream is = getClass().getClassLoader().getResourceAsStream("com/lans/scm/hyc-sync/cassettes/sale-orders-page1.json")) {
            assertNotNull(is);
            return new String(is.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private MappedSaleOrder mapCassetteOrder(String cassetteJson) {
        HycSaleOrderRecord record = parser.parseSaleOrdersPage(cassetteJson).list().get(0);
        CustomerRef customer = new CustomerRef(
                1001, "HYC-C001", "蓝海连锁餐饮徐汇店", 301,
                "陈店长", "13700003001", "上海市徐汇区漕溪北路88号"
        );
        WarehouseRef warehouse = new WarehouseRef(WAREHOUSE_ID, "HYC-WH02", "总部配送中心总仓", DEPT_ID);
        Map<String, GoodsRef> goodsByCode = new LinkedHashMap<>();
        goodsByCode.put("HYC-G001", new GoodsRef(2001, "HYC-G001", "招牌卤牛肉礼盒", "500g/盒", "1,3", 1, false, null));
        goodsByCode.put("HYC-G005", new GoodsRef(2005, "HYC-G005", "秘制麻辣底料", "2kg/桶", "3,4", 1, false, null));
        return HycDomainMapper.mapSaleOrder(record, customer, warehouse, goodsByCode, HycMappingTable.defaultsOnly());
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------
    private HycSaleOrderPersistenceService service() {
        return new HycSaleOrderPersistenceService(
                ordersSaleService,
                orderItemSaleService,
                auditService,
                ordersSaleOutinvService,
                inventoryService,
                deptService
        );
    }

    @SuppressWarnings("unchecked")
    private void stubExisting(OrdersSale existing, List<OrderItemSale> items) {
        when(ordersSaleService.getOne(any(), anyBoolean())).thenReturn(existing);
        when(orderItemSaleService.list(any(LambdaQueryWrapper.class))).thenReturn(items);
    }

    private void stubWarehouseAndDept() {
        Inventory warehouse = new Inventory();
        warehouse.setId(WAREHOUSE_ID);
        warehouse.setEnterpriseId(ENTERPRISE_ID);
        warehouse.setDeptId(DEPT_ID);
        when(inventoryService.getById(any())).thenReturn(warehouse);
        when(deptService.getById(any())).thenReturn(ownTenantDept());
    }

    private Dept ownTenantDept() {
        Dept dept = new Dept();
        dept.setId(DEPT_ID);
        dept.setEnterpriseId(ENTERPRISE_ID);
        dept.setDeptName("门店一部");
        return dept;
    }

    private OrdersSale cleanExistingOrder() {
        OrdersSale order = new OrdersSale();
        order.setId(ORDER_ID);
        order.setEnterpriseId(ENTERPRISE_ID);
        order.setHycOrderId("HYC-ORD-1001");
        order.setHycOrderCode("HYC-SO-20261218-001");
        order.setExecuteState(OrderExecuteState.NOT);
        return order;
    }

    private OrderItemSale cleanExistingItem(long itemId, Integer goodsId) {
        OrderItemSale item = new OrderItemSale();
        item.setId(itemId);
        item.setOrderId(ORDER_ID);
        item.setEnterpriseId(ENTERPRISE_ID);
        item.setGoodsId(goodsId);
        return item;
    }

    private MappedSaleOrder mappedOrder(String hycOrderCode) {
        MappedSaleOrderItem line = new MappedSaleOrderItem(
                1, 2001, "HYC-G001", "招牌卤牛肉礼盒", "500g/盒", "盒",
                "1,3", 1, false,
                new BigDecimal("10"), new BigDecimal("68.00"), new BigDecimal("680.00"),
                null, null, BigDecimal.ZERO, false, null
        );
        return new MappedSaleOrder(
                "HYC", "HYC-ORD-1001", hycOrderCode, "HYC-SO-20261218-001",
                1001, "HYC-C001", "蓝海连锁餐饮徐汇店",
                1001, "蓝海连锁餐饮徐汇店", 5,
                "陈店长", "13700003001", "上海市徐汇区漕溪北路88号",
                WAREHOUSE_ID, "HYC-WH02",
                ORDER_DATE, null, null,
                "1,3",
                new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO, 10L,
                new BigDecimal("680.00"), OrderExecuteState.NOT, false,
                List.of(line)
        );
    }

    private LambdaUpdateWrapper<OrdersSale> asLambdaUpdate(Wrapper<OrdersSale> wrapper) {
        assertTrue(wrapper instanceof LambdaUpdateWrapper, "expected LambdaUpdateWrapper");
        return (LambdaUpdateWrapper<OrdersSale>) wrapper;
    }

    private void assertLineNoRejected(String lineNo, String expectedMessagePart) {
        String detail = """
                {"lineNo":%s,"inventoryCode":"HYC-G001","unitName":"盒","quantity":10,"unitPrice":68.00,"amount":680.00}
                """.formatted(lineNo).strip();
        String envelope = saleOrdersEnvelope("""
                {"orderId":"HYC-ORD-1001","orderCode":"HYC-SO-20261218-001","orderStatus":"AUDITED","customerCode":"HYC-C001","warehouseCode":"HYC-WH02","orderDate":"2026-12-18","details":[%s]}
                """.formatted(detail).strip());
        HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                () -> parser.parseSaleOrdersPage(envelope));
        assertEquals("INVALID_NUMBER", ex.getCode());
        assertTrue(ex.getMessage().contains(expectedMessagePart), ex.getMessage());
    }

    private String saleOrdersEnvelope(String itemJson) {
        return paginationEnvelope(1, 50, 1)
                .replace("\"list\":[]", "\"list\":[" + itemJson + "]");
    }

    private String paginationEnvelope(int pageIndex, int pageSize, long totalCount) {
        return """
                {"code":"200","data":{"pageIndex":%d,"pageSize":%d,"totalCount":%d,"hasMore":false,"list":[]}}
                """.formatted(pageIndex, pageSize, totalCount);
    }
}
