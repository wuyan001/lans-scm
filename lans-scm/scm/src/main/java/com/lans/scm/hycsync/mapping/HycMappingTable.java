package com.lans.scm.hycsync.mapping;

import com.lans.scm.common.DeptType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.SupplierType;
import com.lans.scm.hycsync.model.HycMappingType;

import java.util.*;

public final class HycMappingTable {
    public static final String ELIGIBLE_ORDER_STATUS = "ELIGIBLE";

    private static final Map<HycMappingType, Map<String, String>> DEFAULTS = buildDefaults();

    private final EnumMap<HycMappingType, Map<String, String>> rules;

    public record Rule(HycMappingType mappingType, String hycKey, String lansValue, boolean enabled) {
    }

    public record WarehouseOrgTarget(String orgName, Integer deptType) {
    }

    private HycMappingTable(EnumMap<HycMappingType, Map<String, String>> rules) {
        this.rules = rules;
    }

    public static HycMappingTable defaultsOnly() {
        return withOverrides(List.of());
    }

    public static HycMappingTable withOverrides(Collection<Rule> overrides) {
        EnumMap<HycMappingType, Map<String, String>> merged = new EnumMap<>(HycMappingType.class);
        for (HycMappingType type : HycMappingType.values()) {
            merged.put(type, new LinkedHashMap<>(DEFAULTS.getOrDefault(type, Map.of())));
        }
        if (overrides != null) {
            for (Rule rule : overrides) {
                if (rule.enabled()) {
                    merged.get(rule.mappingType()).put(rule.hycKey().trim(), rule.lansValue().trim());
                }
            }
        }
        EnumMap<HycMappingType, Map<String, String>> frozen = new EnumMap<>(HycMappingType.class);
        for (Map.Entry<HycMappingType, Map<String, String>> entry : merged.entrySet()) {
            frozen.put(entry.getKey(), Collections.unmodifiableMap(entry.getValue()));
        }
        return new HycMappingTable(frozen);
    }

    public Optional<String> lookup(HycMappingType type, String hycKey) {
        if (hycKey == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(rules.get(type).get(hycKey.trim()));
    }

    public String resolveUnit(String hycUnitName) {
        String trimmed = hycUnitName.trim();
        return rules.get(HycMappingType.UNIT).getOrDefault(trimmed, trimmed);
    }

    public boolean isOrderStatusEligible(String hycOrderStatus) {
        return lookup(HycMappingType.ORDER_STATUS, hycOrderStatus)
                .map(ELIGIBLE_ORDER_STATUS::equalsIgnoreCase)
                .orElse(false);
    }

    public Optional<WarehouseOrgTarget> resolveWarehouseOrg(String warehouseClass) {
        return lookup(HycMappingType.WAREHOUSE_CLASS, warehouseClass).map(mapped -> {
            if ("加工中心(门店)".equals(mapped) || String.valueOf(DeptType.ProcessingCenter).equals(mapped)) {
                return new WarehouseOrgTarget("加工中心(门店)", DeptType.ProcessingCenter);
            }
            if ("配送中心".equals(mapped) || String.valueOf(DeptType.PSZX).equals(mapped)) {
                return new WarehouseOrgTarget("配送中心", DeptType.PSZX);
            }
            return new WarehouseOrgTarget(mapped, null);
        });
    }

    public Map<String, String> rulesFor(HycMappingType type) {
        return rules.get(type);
    }

    private static Map<HycMappingType, Map<String, String>> buildDefaults() {
        EnumMap<HycMappingType, Map<String, String>> map = new EnumMap<>(HycMappingType.class);

        Map<String, String> goodsUsage = new LinkedHashMap<>();
        goodsUsage.put("销售", String.valueOf(MaterialTypes.SALE));
        goodsUsage.put("采购", String.valueOf(MaterialTypes.PURCHASE));
        goodsUsage.put("自制", String.valueOf(MaterialTypes.PROCESSSELF));
        goodsUsage.put("耗用", String.valueOf(MaterialTypes.SALE_ATTACH));
        map.put(HycMappingType.GOODS_USAGE, Collections.unmodifiableMap(goodsUsage));

        Map<String, String> supplierClass = new LinkedHashMap<>();
        supplierClass.put("总部供应商", String.valueOf(SupplierType.ZB));
        supplierClass.put("门店供应商", String.valueOf(SupplierType.NORMAL));
        supplierClass.put("本地供应商", String.valueOf(SupplierType.NORMAL));
        supplierClass.put("配送中心", String.valueOf(SupplierType.PSZX));
        map.put(HycMappingType.SUPPLIER_CLASS, Collections.unmodifiableMap(supplierClass));

        Map<String, String> warehouseClass = new LinkedHashMap<>();
        warehouseClass.put("加工中心(门店仓库)", "加工中心(门店)");
        warehouseClass.put("配送中心仓库", "配送中心");
        map.put(HycMappingType.WAREHOUSE_CLASS, Collections.unmodifiableMap(warehouseClass));

        Map<String, String> unit = new LinkedHashMap<>();
        unit.put("千克", "kg");
        unit.put("公斤", "kg");
        unit.put("克", "g");
        unit.put("升", "L");
        unit.put("毫升", "ml");
        unit.put("kg", "kg");
        unit.put("g", "g");
        unit.put("盒", "盒");
        unit.put("袋", "袋");
        unit.put("个", "个");
        unit.put("桶", "桶");
        unit.put("件", "件");
        unit.put("箱", "箱");
        map.put(HycMappingType.UNIT, Collections.unmodifiableMap(unit));

        Map<String, String> orderStatus = new LinkedHashMap<>();
        orderStatus.put("AUDITED", ELIGIBLE_ORDER_STATUS);
        map.put(HycMappingType.ORDER_STATUS, Collections.unmodifiableMap(orderStatus));

        return map;
    }
}
