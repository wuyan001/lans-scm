package com.lans.scm.hycsync;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.lans.scm.common.DeptType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.hycsync.boundary.HycConfigValidator;
import com.lans.scm.hycsync.entity.HycFieldMapping;
import com.lans.scm.hycsync.entity.HycSyncConfig;
import com.lans.scm.hycsync.entity.HycSyncLog;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.mapping.HycDomainMapper;
import com.lans.scm.hycsync.mapping.MappedModels;
import com.lans.scm.hycsync.mapper.HycFieldMappingMapper;
import com.lans.scm.hycsync.mapper.HycSyncConfigMapper;
import com.lans.scm.hycsync.mapping.HycMappingTable;
import com.lans.scm.hycsync.mapping.HycMappingTable.Rule;
import com.lans.scm.hycsync.mapping.HycMappingTable.WarehouseOrgTarget;
import com.lans.scm.hycsync.model.HycGoodsRecord;
import com.lans.scm.hycsync.model.HycMappingType;
import com.lans.scm.hycsync.model.HycRecordStatus;
import com.lans.scm.hycsync.model.HycSupplierRecord;
import com.lans.scm.hycsync.model.HycSyncScope;
import com.lans.scm.hycsync.adapter.HycClientRouter;
import com.lans.scm.hycsync.crypto.HycSecretCipher;
import com.lans.scm.hycsync.service.HycConfigService;
import com.lans.scm.hycsync.service.HycMasterDataSyncService;
import com.lans.scm.hycsync.service.HycOutboundWritebackService;
import com.lans.scm.hycsync.service.HycSaleOrderSyncService;
import com.lans.scm.hycsync.service.HycSyncAuditService;
import com.lans.scm.hycsync.service.HycSyncOrchestrator;
import com.lans.scm.hycsync.service.HycSyncSummary;
import com.lans.scm.hycsync.web.HycWebDto.HycMappingSaveRequest;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class HycMappingAndConfigGuardTest {

    @BeforeAll
    static void initTableInfo() {
        MapperBuilderAssistant assistant = new MapperBuilderAssistant(new MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, HycFieldMapping.class);
        TableInfoHelper.initTableInfo(assistant, HycSyncConfig.class);
    }

    // ------------------------------------------------------------------
    // 1. Disabled rule rows block the built-in defaults
    // ------------------------------------------------------------------

    @Test
    void disabledBuiltInKeysAreBlockedAndNeverFallBackToDefaults() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.GOODS_USAGE, " 销售 ", "9", false),
                new Rule(HycMappingType.ORDER_STATUS, "AUDITED", "ELIGIBLE", false)
        ));
        assertTrue(table.lookup(HycMappingType.GOODS_USAGE, "销售").isEmpty());
        assertTrue(table.lookup(HycMappingType.GOODS_USAGE, "  销售  ").isEmpty());
        assertFalse(table.isOrderStatusEligible(" AUDITED "));
        // Other built-in keys are untouched.
        assertEquals(String.valueOf(MaterialTypes.PURCHASE),
                table.lookup(HycMappingType.GOODS_USAGE, "采购").orElseThrow());
    }

    @Test
    void isDefaultFallbackAppliesToUnknownKeysButNotToDisabledKeys() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.GOODS_USAGE, "赠品", "5", true, true)
        ));
        assertEquals("5", table.lookup(HycMappingType.GOODS_USAGE, "赠品").orElseThrow());
        assertEquals("5", table.lookup(HycMappingType.GOODS_USAGE, "完全未知").orElseThrow());

        HycMappingTable blocked = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.GOODS_USAGE, "赠品", "5", true, true),
                new Rule(HycMappingType.GOODS_USAGE, "销售", "1", false, true)
        ));
        assertTrue(blocked.lookup(HycMappingType.GOODS_USAGE, "销售").isEmpty());
        assertEquals("5", blocked.lookup(HycMappingType.GOODS_USAGE, "未知").orElseThrow());
    }

    @Test
    void defaultsOnlyKeepsLegacyApprovalBehavior() {
        HycMappingTable defaults = HycMappingTable.defaultsOnly();
        assertEquals(String.valueOf(MaterialTypes.SALE),
                defaults.lookup(HycMappingType.GOODS_USAGE, "销售").orElseThrow());
        assertTrue(defaults.lookup(HycMappingType.GOODS_USAGE, "未知键").isEmpty());
        assertTrue(defaults.isOrderStatusEligible("AUDITED"));
        assertFalse(defaults.isOrderStatusEligible("DRAFT"));
        // Backwards compatible 4-arg Rule constructor still exists.
        Rule compat = new Rule(HycMappingType.UNIT, "大箱", "箱", true);
        assertFalse(compat.isDefault());
        assertTrue(compat.enabled());
        assertEquals("大箱", compat.hycKey());
    }

    // ------------------------------------------------------------------
    // 2. Bidirectional trim on write side and lookup side
    // ------------------------------------------------------------------

    @Test
    void lookupSideTrimsBothRuleKeysAndLookupInput() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.UNIT, " 大箱 ", " 箱 ", true),
                new Rule(HycMappingType.WAREHOUSE_CLASS, " 加工中心(门店仓库) ", "加工中心(门店)", true)
        ));
        assertEquals("箱", table.resolveUnit(" 大箱 "));
        assertEquals("箱", table.lookup(HycMappingType.UNIT, " 大箱 ").orElseThrow());
        WarehouseOrgTarget target = table.resolveWarehouseOrg("  加工中心(门店仓库)  ").orElseThrow();
        assertEquals("加工中心(门店)", target.orgName());
        assertEquals(Integer.valueOf(DeptType.ProcessingCenter), target.deptType());
    }

    @Test
    void saveMappingTrimsAndNormalizesValuesBeforePersisting() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycConfigService service = newConfigService(mappingMapper);

        HycFieldMapping saved = service.saveMapping(7, new HycMappingSaveRequest(
                null, "GOODS_USAGE", " 赠品 ", " 3, 1 ,2 ", "赠品", true, true, null
        ));

        assertEquals("赠品", saved.getHycKey());
        assertEquals("3,1,2", saved.getLansValue());
        ArgumentCaptor<HycFieldMapping> captor = ArgumentCaptor.forClass(HycFieldMapping.class);
        verify(mappingMapper).insert(captor.capture());
        assertEquals("赠品", captor.getValue().getHycKey());
        assertEquals("3,1,2", captor.getValue().getLansValue());
        // Saving an enabled default row clears isDefault on sibling rows.
        verify(mappingMapper).update(isNull(), any());
    }

    @Test
    void saveMappingNormalizesOrderStatusToUpperCase() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycConfigService service = newConfigService(mappingMapper);

        HycFieldMapping saved = service.saveMapping(7, new HycMappingSaveRequest(
                null, "ORDER_STATUS", " audited ", " eligible ", null, null, null, null
        ));
        assertEquals("audited", saved.getHycKey());
        assertEquals("ELIGIBLE", saved.getLansValue());
        assertTrue(Boolean.TRUE.equals(saved.getEnabled()));
        assertFalse(Boolean.TRUE.equals(saved.getIsDefault()));
    }

    // ------------------------------------------------------------------
    // 3. HycConfigValidator target value validation
    // ------------------------------------------------------------------

    @Test
    void validatorRejectsIllegalGoodsUsageValues() {
        HycConfigValidator validator = new HycConfigValidator();
        for (String bad : List.of("", "   ", ",", "3,", ",3", "3,,1", "abc", "3,abc")) {
            assertThrows(HycBoundaryException.class,
                    () -> validator.validateMapping("GOODS_USAGE", "赠品", bad),
                    "GOODS_USAGE should reject: '" + bad + "'");
        }
        assertDoesNotThrow(() -> validator.validateMapping("GOODS_USAGE", "赠品", "3"));
        assertDoesNotThrow(() -> validator.validateMapping("GOODS_USAGE", "赠品", "1,3"));
        assertDoesNotThrow(() -> validator.validateMapping("GOODS_USAGE", "赠品", " 1, 3 "));
    }

    @Test
    void validatorRejectsIllegalSupplierClassAndOrderStatusValues() {
        HycConfigValidator validator = new HycConfigValidator();
        assertThrows(HycBoundaryException.class,
                () -> validator.validateMapping("SUPPLIER_CLASS", "总部供应商", "abc"));
        assertDoesNotThrow(() -> validator.validateMapping("SUPPLIER_CLASS", "总部供应商", " 2 "));
        assertThrows(HycBoundaryException.class,
                () -> validator.validateMapping("ORDER_STATUS", "AUDITED", "MAYBE"));
        assertDoesNotThrow(() -> validator.validateMapping("ORDER_STATUS", "AUDITED", " eligible "));
        assertDoesNotThrow(() -> validator.validateMapping("ORDER_STATUS", "AUDITED", "INELIGIBLE"));
        assertDoesNotThrow(() -> validator.validateMapping("WAREHOUSE_CLASS", "配送中心仓库", "配送中心"));
        assertDoesNotThrow(() -> validator.validateMapping("UNIT", "千克", "kg"));
    }

    // ------------------------------------------------------------------
    // 4. loadMappingTable passes enabled / isDefault through faithfully
    // ------------------------------------------------------------------

    @Test
    void loadMappingTablePreservesDisabledAndDefaultRows() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycFieldMapping disabledRow = new HycFieldMapping();
        disabledRow.setMappingType("GOODS_USAGE");
        disabledRow.setHycKey("销售");
        disabledRow.setLansValue("9");
        disabledRow.setEnabled(false);
        disabledRow.setIsDefault(false);

        HycFieldMapping defaultRow = new HycFieldMapping();
        defaultRow.setMappingType("GOODS_USAGE");
        defaultRow.setHycKey("赠品");
        defaultRow.setLansValue("5");
        defaultRow.setEnabled(true);
        defaultRow.setIsDefault(true);

        when(mappingMapper.selectList(any())).thenReturn(List.of(disabledRow, defaultRow));

        HycConfigService service = newConfigService(mappingMapper);
        HycMappingTable table = service.loadMappingTable(7);

        assertTrue(table.lookup(HycMappingType.GOODS_USAGE, "销售").isEmpty());
        assertEquals("5", table.lookup(HycMappingType.GOODS_USAGE, "赠品").orElseThrow());
        assertEquals("5", table.lookup(HycMappingType.GOODS_USAGE, "未知键").orElseThrow());
    }

    // ------------------------------------------------------------------
    // 5. HycSyncOrchestrator switch enforcement
    // ------------------------------------------------------------------

    private HycSyncConfig enabledConfig() {
        HycSyncConfig config = new HycSyncConfig();
        config.setEnterpriseId(7);
        config.setEnabled(true);
        return config;
    }

    @Test
    void triggerRejectsWhenMasterSwitchIsOff() {
        HycConfigService configService = mock(HycConfigService.class);
        HycMasterDataSyncService masterDataSyncService = mock(HycMasterDataSyncService.class);
        HycSaleOrderSyncService saleOrderSyncService = mock(HycSaleOrderSyncService.class);
        HycOutboundWritebackService outboundWritebackService = mock(HycOutboundWritebackService.class);
        HycSyncOrchestrator orchestrator = new HycSyncOrchestrator(
                configService, masterDataSyncService, saleOrderSyncService, outboundWritebackService,
                mock(HycSyncAuditService.class), mock(HycClientRouter.class));

        HycSyncConfig config = enabledConfig();
        config.setEnabled(false);
        when(configService.requireConfigEntity(7)).thenReturn(config);

        HycSyncException ex = assertThrows(HycSyncException.class,
                () -> orchestrator.trigger(7, HycSyncScope.ALL, false));
        assertEquals("SYNC_DISABLED", ex.getCode());
        verifyNoInteractions(masterDataSyncService, saleOrderSyncService, outboundWritebackService);
    }

    @Test
    void triggerRejectsSingleScopeWhoseDomainSwitchIsOff() {
        HycConfigService configService = mock(HycConfigService.class);
        HycMasterDataSyncService masterDataSyncService = mock(HycMasterDataSyncService.class);
        HycSaleOrderSyncService saleOrderSyncService = mock(HycSaleOrderSyncService.class);
        HycOutboundWritebackService outboundWritebackService = mock(HycOutboundWritebackService.class);
        HycSyncOrchestrator orchestrator = new HycSyncOrchestrator(
                configService, masterDataSyncService, saleOrderSyncService, outboundWritebackService,
                mock(HycSyncAuditService.class), mock(HycClientRouter.class));

        HycSyncConfig config = enabledConfig();
        config.setSyncGoods(false);
        when(configService.requireConfigEntity(7)).thenReturn(config);

        HycSyncException ex = assertThrows(HycSyncException.class,
                () -> orchestrator.trigger(7, HycSyncScope.GOODS, false));
        assertEquals("SYNC_SCOPE_DISABLED", ex.getCode());
        verifyNoInteractions(masterDataSyncService, saleOrderSyncService, outboundWritebackService);
    }

    @Test
    void triggerWithAllScopeSkipsDisabledDomainsInsteadOfFailing() {
        HycConfigService configService = mock(HycConfigService.class);
        HycMasterDataSyncService masterDataSyncService = mock(HycMasterDataSyncService.class);
        HycSaleOrderSyncService saleOrderSyncService = mock(HycSaleOrderSyncService.class);
        HycOutboundWritebackService outboundWritebackService = mock(HycOutboundWritebackService.class);
        HycSyncOrchestrator orchestrator = new HycSyncOrchestrator(
                configService, masterDataSyncService, saleOrderSyncService, outboundWritebackService,
                mock(HycSyncAuditService.class), mock(HycClientRouter.class));

        HycSyncConfig config = enabledConfig();
        config.setSyncGoods(false);
        when(configService.requireConfigEntity(7)).thenReturn(config);
        when(masterDataSyncService.syncSuppliers(anyInt(), any(), any(), any()))
                .thenReturn(HycSyncSummary.empty());
        when(masterDataSyncService.syncWarehouses(anyInt(), any(), any(), any()))
                .thenReturn(HycSyncSummary.empty());
        when(masterDataSyncService.syncCustomers(anyInt(), any(), any(), any()))
                .thenReturn(HycSyncSummary.empty());
        when(saleOrderSyncService.syncSaleOrders(anyInt(), any(), any(), any(), anyBoolean()))
                .thenReturn(HycSyncSummary.empty());
        when(outboundWritebackService.syncOutboundWritebacks(anyInt(), any(), any()))
                .thenReturn(HycSyncSummary.empty());

        Map<String, Object> results = orchestrator.trigger(7, HycSyncScope.ALL, false);

        verify(masterDataSyncService, never()).syncGoods(anyInt(), any(), any(), any());
        verify(masterDataSyncService, times(1)).syncSuppliers(anyInt(), any(), any(), any());
        verify(masterDataSyncService, times(1)).syncWarehouses(anyInt(), any(), any(), any());
        verify(masterDataSyncService, times(1)).syncCustomers(anyInt(), any(), any(), any());
        verify(saleOrderSyncService, times(1)).syncSaleOrders(anyInt(), any(), any(), any(), anyBoolean());
        verify(outboundWritebackService, times(1)).syncOutboundWritebacks(anyInt(), any(), any());

        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> details = (Map<String, Map<String, Object>>) results.get("details");
        assertFalse(details.containsKey("GOODS"));
        assertTrue(details.containsKey("SUPPLIER"));
        assertEquals(0, results.get("failed"));
    }


    // ------------------------------------------------------------------
    // 3b. Integer-coded targets are validated against the real constants and
    //     the validator and the mapper share one parser.
    // ------------------------------------------------------------------

    @Test
    void validatorRejectsCodesOutsideTheMaterialTypeConstants() {
        HycConfigValidator validator = new HycConfigValidator();
        for (String bad : List.of("0", "7", "99", "-1", "3,9", "1,,2")) {
            HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                    () -> validator.validateMapping("GOODS_USAGE", "赠品", bad),
                    "GOODS_USAGE should reject: '" + bad + "'");
            assertEquals("INVALID_MAPPING_VALUE", ex.getCode());
        }
        // Every constant of MaterialTypes is accepted, alone or combined.
        for (int code : List.of(1, 2, 3, 4, 5, 6)) {
            assertDoesNotThrow(() -> validator.validateMapping("GOODS_USAGE", "赠品", String.valueOf(code)));
        }
    }

    @Test
    void validatorRejectsCodesOutsideTheSupplierTypeConstants() {
        HycConfigValidator validator = new HycConfigValidator();
        for (String bad : List.of("0", "4", "5", "98", "1,2")) {
            assertThrows(HycBoundaryException.class,
                    () -> validator.validateMapping("SUPPLIER_CLASS", "总部供应商", bad),
                    "SUPPLIER_CLASS should reject: '" + bad + "'");
        }
        for (int code : List.of(1, 2, 3, 99)) {
            assertDoesNotThrow(() -> validator.validateMapping("SUPPLIER_CLASS", "总部供应商", String.valueOf(code)));
        }
    }

    @Test
    void builtInMappingDefaultsAreAllValidCodes() {
        HycMappingTable defaults = HycMappingTable.defaultsOnly();
        for (String key : List.of("销售", "采购", "自制", "耗用")) {
            assertDoesNotThrow(() -> new HycConfigValidator().validateMapping(
                    "GOODS_USAGE", key, defaults.lookup(HycMappingType.GOODS_USAGE, key).orElseThrow()));
        }
        for (String key : List.of("总部供应商", "门店供应商", "本地供应商", "配送中心")) {
            assertDoesNotThrow(() -> new HycConfigValidator().validateMapping(
                    "SUPPLIER_CLASS", key, defaults.lookup(HycMappingType.SUPPLIER_CLASS, key).orElseThrow()));
        }
    }

    @Test
    void mapperFlattensCommaSeparatedGoodsUsageTarget() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.GOODS_USAGE, "销售", "3,4", true)
        ));
        HycGoodsRecord record = new HycGoodsRecord("HYC-G1", "货品A", null, null, "盒", "糕点",
                List.of("销售", "耗用"), null, HycRecordStatus.ENABLED, "2026-12-18 10:00:00");

        MappedModels.MappedGoods mapped = HycDomainMapper.mapGoods(record, table);

        assertEquals("3,4,5", mapped.materialTypes(), "every segment of the target is added, sorted");
    }

    @Test
    void saveLoadAndMapAgreeOnACommaSeparatedGoodsUsage() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycConfigService service = newConfigService(mappingMapper);
        ArgumentCaptor<HycFieldMapping> saved = ArgumentCaptor.forClass(HycFieldMapping.class);

        // save
        service.saveMapping(7, new HycMappingSaveRequest(
                null, "GOODS_USAGE", "销售", " 3, 4 ", "销售采购", null, null, null));
        verify(mappingMapper).insert(saved.capture());
        // load
        when(mappingMapper.selectList(any())).thenReturn(List.of(saved.getValue()));
        HycMappingTable table = service.loadMappingTable(7);
        // map
        HycGoodsRecord record = new HycGoodsRecord("HYC-G1", "货品A", null, null, "盒", "糕点",
                List.of("销售"), null, HycRecordStatus.ENABLED, "2026-12-18 10:00:00");
        MappedModels.MappedGoods mapped = HycDomainMapper.mapGoods(record, table);

        assertEquals("3,4", saved.getValue().getLansValue());
        assertEquals("3,4", mapped.materialTypes());
    }

    // ------------------------------------------------------------------
    // 3c. saveMapping is atomic and defensive about ids, keys and defaults
    // ------------------------------------------------------------------

    @Test
    void saveMappingRejectsUnknownExplicitIdInsteadOfFallingBackToAnotherRow() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycFieldMapping otherRow = mappingRow(11L, "UNIT", "千克", "kg", true);
        when(mappingMapper.selectList(any())).thenReturn(List.of(otherRow));
        HycConfigService service = newConfigService(mappingMapper);

        HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                () -> service.saveMapping(7, new HycMappingSaveRequest(
                        99L, "UNIT", "千克", "公斤", null, true, true, null)));

        assertEquals("MAPPING_NOT_FOUND", ex.getCode());
        verify(mappingMapper, never()).insert(any(HycFieldMapping.class));
        verify(mappingMapper, never()).updateById(any(HycFieldMapping.class));
        verify(mappingMapper, never()).update(any(), any());
    }

    @Test
    void saveMappingRejectsDuplicateNormalizedKeyAndKeepsExistingDefaultIntact() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycFieldMapping purchase = mappingRow(1L, "GOODS_USAGE", "采购", "4", true);
        HycFieldMapping sale = mappingRow(2L, "GOODS_USAGE", "销售", "3", true);
        sale.setIsDefault(true);
        when(mappingMapper.selectList(any())).thenReturn(List.of(purchase, sale));
        HycConfigService service = newConfigService(mappingMapper);

        // Renaming 采购 to " 销售 " collides with the 销售 row after trimming.
        HycBoundaryException ex = assertThrows(HycBoundaryException.class,
                () -> service.saveMapping(7, new HycMappingSaveRequest(
                        1L, "GOODS_USAGE", " 销售 ", "1", null, true, true, null)));

        assertEquals("DUPLICATE_MAPPING_KEY", ex.getCode());
        // Nothing was written: the existing default row keeps isDefault = true.
        verify(mappingMapper, never()).update(isNull(), any());
        verify(mappingMapper, never()).updateById(any(HycFieldMapping.class));
        assertTrue(sale.getIsDefault());
    }

    @Test
    void saveMappingClearsSiblingDefaultsOnlyForTheSavedDefaultRow() {
        HycFieldMappingMapper mappingMapper = mock(HycFieldMappingMapper.class);
        HycFieldMapping oldDefault = mappingRow(1L, "GOODS_USAGE", "赠品", "5", true);
        oldDefault.setIsDefault(true);
        HycFieldMapping other = mappingRow(2L, "GOODS_USAGE", "其他", "6", true);
        HycFieldMapping target = mappingRow(3L, "GOODS_USAGE", "备用", "2", true);
        when(mappingMapper.selectList(any())).thenReturn(List.of(oldDefault, other, target));
        HycConfigService service = newConfigService(mappingMapper);

        HycFieldMapping saved = service.saveMapping(7, new HycMappingSaveRequest(
                3L, "GOODS_USAGE", "备用", "2", null, true, true, null));

        assertTrue(saved.getIsDefault());
        ArgumentCaptor<Wrapper<HycFieldMapping>> clear = ArgumentCaptor.forClass(Wrapper.class);
        verify(mappingMapper).update(isNull(), clear.capture());
        String segment = clear.getValue().getSqlSegment();
        assertTrue(segment.contains("id <>"), "the saved row is excluded from the default reset: " + segment);
        verify(mappingMapper).updateById(target);
        verify(mappingMapper, never()).insert(any(HycFieldMapping.class));
    }

    private HycFieldMapping mappingRow(Long id, String type, String key, String value, boolean enabled) {
        HycFieldMapping row = new HycFieldMapping();
        row.setId(id);
        row.setEnterpriseId(7);
        row.setMappingType(type);
        row.setHycKey(key);
        row.setLansValue(value);
        row.setEnabled(enabled);
        row.setIsDefault(false);
        return row;
    }

    // ------------------------------------------------------------------
    // 3d. Unit resolution: inbound default fallback, disabled rows, and the
    //     dedicated outbound (reverse) resolver.
    // ------------------------------------------------------------------

    @Test
    void resolveUnitAppliesTheDefaultFallbackInbound() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.UNIT, "外箱", "箱", true, true)
        ));
        assertEquals("箱", table.resolveUnit("外箱"));
        assertEquals("箱", table.resolveUnit("从未见过的单位"), "unknown units use the default rule");
        assertEquals("kg", table.resolveUnit("千克"), "explicit rules still win over the default");
        assertEquals("箱", table.resolveUnit(" 外箱 "), "lookup trims both sides");
    }

    @Test
    void resolveUnitKeepsTheOriginalNameForDisabledRowsEvenWithADefault() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.UNIT, "外箱", "箱", true, true),
                new Rule(HycMappingType.UNIT, "千克", "kg", false)
        ));
        assertEquals("千克", table.resolveUnit(" 千克 "), "a disabled key is neither mapped nor defaulted");
        assertTrue(table.lookup(HycMappingType.UNIT, "千克").isEmpty());
        assertEquals("g", table.resolveUnit("克"), "built-in rules remain available");
    }

    @Test
    void resolveOutboundUnitReversesOnlyTheUnitRules() {
        HycMappingTable defaults = HycMappingTable.defaultsOnly();
        // Identity rules stay stable (approval baseline for the outbound push).
        assertEquals("盒", defaults.resolveOutboundUnit("盒"));
        assertEquals("桶", defaults.resolveOutboundUnit(" 桶 "));
        // Ambiguous aliases resolve to one canonical HYC name.
        assertEquals("千克", defaults.resolveOutboundUnit("kg"));
        assertEquals("克", defaults.resolveOutboundUnit("g"));
        assertEquals("升", defaults.resolveOutboundUnit("L"));
        assertEquals("毫升", defaults.resolveOutboundUnit("ml"));
        // A LANS name no rule produces is sent unchanged.
        assertEquals("托盘", defaults.resolveOutboundUnit("托盘"));
        assertNull(defaults.resolveOutboundUnit(null));
    }

    @Test
    void resolveOutboundUnitPrefersAnExplicitRuleOverABuiltInAlias() {
        HycMappingTable table = HycMappingTable.withOverrides(List.of(
                new Rule(HycMappingType.UNIT, "外箱", "箱", true, true),
                new Rule(HycMappingType.UNIT, "公斤", "kg", false)
        ));
        // Inbound: 外箱 -> 箱. Outbound of a LANS "箱" line goes back to the
        // tenant's own HYC name, not to the built-in identity rule.
        assertEquals("箱", table.resolveUnit("外箱"));
        assertEquals("外箱", table.resolveOutboundUnit("箱"));
        // A disabled alias is no longer a reverse candidate.
        assertEquals("千克", table.resolveOutboundUnit("kg"));
    }

    // ------------------------------------------------------------------
    // 5b. Retry honours the same switches as trigger, before any HYC access.
    // ------------------------------------------------------------------

    private HycSyncOrchestrator orchestrator(HycConfigService configService, HycClientRouter router,
                                             HycMasterDataSyncService masterDataSyncService,
                                             HycSaleOrderSyncService saleOrderSyncService,
                                             HycOutboundWritebackService outboundWritebackService) {
        return orchestrator(configService, router, masterDataSyncService, saleOrderSyncService,
                outboundWritebackService, mock(HycSyncAuditService.class));
    }

    private HycSyncOrchestrator orchestrator(HycConfigService configService, HycClientRouter router,
                                             HycMasterDataSyncService masterDataSyncService,
                                             HycSaleOrderSyncService saleOrderSyncService,
                                             HycOutboundWritebackService outboundWritebackService,
                                             HycSyncAuditService auditService) {
        return new HycSyncOrchestrator(
                configService, masterDataSyncService, saleOrderSyncService, outboundWritebackService,
                auditService, router);
    }

    private HycSyncLog goodsLog() {
        HycSyncLog log = new HycSyncLog();
        log.setEnterpriseId(7);
        log.setSyncType("GOODS");
        log.setBizKey("HYC-G1");
        log.setStatus("FAILED");
        return log;
    }

    @Test
    void retryIsRejectedWhenTheMasterSwitchIsOff() {
        HycConfigService configService = mock(HycConfigService.class);
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncConfig config = enabledConfig();
        config.setEnabled(false);
        when(configService.requireConfigEntity(7)).thenReturn(config);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        when(auditService.findLogById(7, 5L)).thenReturn(java.util.Optional.of(goodsLog()));
        HycSyncOrchestrator orchestrator = orchestrator(configService, router,
                mock(HycMasterDataSyncService.class), mock(HycSaleOrderSyncService.class),
                mock(HycOutboundWritebackService.class), auditService);

        HycSyncException byKey = assertThrows(HycSyncException.class,
                () -> orchestrator.retry(7, null, "GOODS", "HYC-G1"));
        HycSyncException byLog = assertThrows(HycSyncException.class,
                () -> orchestrator.retry(7, 5L, null, null));

        assertEquals("SYNC_DISABLED", byKey.getCode());
        assertEquals("SYNC_DISABLED", byLog.getCode());
        // The switch is enforced before credentials are decrypted or HYC is called.
        verify(configService, never()).toConnectionSpec(any());
        verifyNoInteractions(router);
    }

    @Test
    void retryIsRejectedWhenTheTargetDomainSwitchIsOff() {
        HycConfigService configService = mock(HycConfigService.class);
        HycClientRouter router = mock(HycClientRouter.class);
        HycSyncConfig config = enabledConfig();
        config.setSyncGoods(false);
        config.setSyncSaleOutbound(false);
        when(configService.requireConfigEntity(7)).thenReturn(config);
        HycMasterDataSyncService masterDataSyncService = mock(HycMasterDataSyncService.class);
        HycOutboundWritebackService outboundWritebackService = mock(HycOutboundWritebackService.class);
        HycSyncAuditService auditService = mock(HycSyncAuditService.class);
        HycSyncLog goodsLog = goodsLog();
        HycSyncLog outboundLog = new HycSyncLog();
        outboundLog.setEnterpriseId(7);
        outboundLog.setSyncType("SALE_OUTBOUND");
        outboundLog.setBizKey("OUT-001");
        when(auditService.findLogById(7, 6L)).thenReturn(java.util.Optional.of(goodsLog));
        when(auditService.findLogById(7, 7L)).thenReturn(java.util.Optional.of(outboundLog));
        HycSyncOrchestrator orchestrator = orchestrator(configService, router, masterDataSyncService,
                mock(HycSaleOrderSyncService.class), outboundWritebackService, auditService);

        HycSyncException goods = assertThrows(HycSyncException.class,
                () -> orchestrator.retry(7, null, "GOODS", "HYC-G1"));
        HycSyncException outbound = assertThrows(HycSyncException.class,
                () -> orchestrator.retry(7, 7L, null, null));

        assertEquals("SYNC_SCOPE_DISABLED", goods.getCode());
        assertEquals("SYNC_SCOPE_DISABLED", outbound.getCode());
        verify(configService, never()).toConnectionSpec(any());
        verifyNoInteractions(router, masterDataSyncService, outboundWritebackService);
    }

    private HycConfigService newConfigService(HycFieldMappingMapper mappingMapper) {
        return new HycConfigService(
                mock(HycSyncConfigMapper.class),
                mappingMapper,
                new HycConfigValidator(),
                mock(HycSecretCipher.class),
                mock(HycClientRouter.class)
        );
    }
}
