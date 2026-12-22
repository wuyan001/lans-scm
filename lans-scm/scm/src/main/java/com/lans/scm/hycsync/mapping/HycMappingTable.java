package com.lans.scm.hycsync.mapping;

import com.lans.scm.common.DeptType;
import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.SupplierType;
import com.lans.scm.hycsync.exception.HycSyncException;
import com.lans.scm.hycsync.model.HycMappingType;

import java.util.*;

public final class HycMappingTable {
    public static final String ELIGIBLE_ORDER_STATUS = "ELIGIBLE";

    private static final Map<HycMappingType, Map<String, String>> DEFAULTS = buildDefaults();

    private final EnumMap<HycMappingType, Map<String, String>> rules;
    private final EnumMap<HycMappingType, Set<String>> disabledKeys;
    private final EnumMap<HycMappingType, String> defaultFallbacks;
    private final Map<String, List<String>> unitKeysByLansValue;

    public record Rule(HycMappingType mappingType, String hycKey, String lansValue, boolean enabled, boolean isDefault) {
        public Rule(HycMappingType mappingType, String hycKey, String lansValue, boolean enabled) {
            this(mappingType, hycKey, lansValue, enabled, false);
        }
    }

    public record WarehouseOrgTarget(String orgName, Integer deptType) {
    }

    private HycMappingTable(
            EnumMap<HycMappingType, Map<String, String>> rules,
            EnumMap<HycMappingType, Set<String>> disabledKeys,
            EnumMap<HycMappingType, String> defaultFallbacks,
            Map<String, List<String>> unitKeysByLansValue
    ) {
        this.rules = rules;
        this.disabledKeys = disabledKeys;
        this.defaultFallbacks = defaultFallbacks;
        this.unitKeysByLansValue = unitKeysByLansValue;
    }

    public static HycMappingTable defaultsOnly() {
        return withOverrides(List.of());
    }

    public static HycMappingTable withOverrides(Collection<Rule> overrides) {
        EnumMap<HycMappingType, Map<String, String>> explicit = new EnumMap<>(HycMappingType.class);
        EnumMap<HycMappingType, Set<String>> disabledKeys = new EnumMap<>(HycMappingType.class);
        EnumMap<HycMappingType, String> defaultFallbacks = new EnumMap<>(HycMappingType.class);

        if (overrides != null) {
            for (Rule rule : overrides) {
                if (rule == null || rule.mappingType() == null) {
                    continue;
                }
                String key = rule.hycKey() == null ? null : rule.hycKey().trim();
                if (key == null || key.isEmpty()) {
                    continue;
                }
                HycMappingType type = rule.mappingType();
                if (rule.enabled()) {
                    String value = rule.lansValue() == null ? null : rule.lansValue().trim();
                    if (value == null) {
                        continue;
                    }
                    explicit.computeIfAbsent(type, t -> new LinkedHashMap<>()).put(key, value);
                    if (rule.isDefault() && type != HycMappingType.ORDER_STATUS) {
                        defaultFallbacks.putIfAbsent(type, value);
                    }
                } else {
                    disabledKeys.computeIfAbsent(type, t -> new LinkedHashSet<>()).add(key);
                }
            }
        }

        EnumMap<HycMappingType, Map<String, String>> frozen = new EnumMap<>(HycMappingType.class);
        for (HycMappingType type : HycMappingType.values()) {
            Map<String, String> merged = new LinkedHashMap<>(DEFAULTS.getOrDefault(type, Map.of()));
            merged.putAll(explicit.getOrDefault(type, Map.of()));
            // A disabled rule row must remove the key entirely so it can never
            // fall back to the built-in DEFAULTS (or the isDefault fallback).
            merged.keySet().removeAll(disabledKeys.getOrDefault(type, Set.of()));
            frozen.put(type, Collections.unmodifiableMap(merged));
        }
        return new HycMappingTable(frozen, disabledKeys, defaultFallbacks, reverseUnitIndex(
                frozen.get(HycMappingType.UNIT),
                explicit.getOrDefault(HycMappingType.UNIT, Map.of())
        ));
    }

    /**
     * LANS unit name -> HYC unit names whose enabled rule maps to it. Explicitly
     * configured rules come first (declaration order), then the remaining
     * built-in rules, so a tenant's own rule wins over a built-in alias.
     */
    private static Map<String, List<String>> reverseUnitIndex(
            Map<String, String> unitRules,
            Map<String, String> explicitUnitRules
    ) {
        Map<String, List<String>> index = new LinkedHashMap<>();
        for (Map.Entry<String, String> rule : explicitUnitRules.entrySet()) {
            if (unitRules.containsKey(rule.getKey())) {
                index.computeIfAbsent(rule.getValue(), k -> new ArrayList<>()).add(rule.getKey());
            }
        }
        for (Map.Entry<String, String> rule : unitRules.entrySet()) {
            if (!explicitUnitRules.containsKey(rule.getKey()) && !explicitUnitRules.containsValue(rule.getValue())) {
                index.computeIfAbsent(rule.getValue(), k -> new ArrayList<>()).add(rule.getKey());
            }
        }
        return Collections.unmodifiableMap(index);
    }

    public Optional<String> lookup(HycMappingType type, String hycKey) {
        if (type == null || hycKey == null) {
            return Optional.empty();
        }
        String trimmed = hycKey.trim();
        if (trimmed.isEmpty()) {
            return Optional.empty();
        }
        // An explicitly disabled key never resolves, not even via the isDefault fallback.
        Set<String> disabled = disabledKeys.get(type);
        if (disabled != null && disabled.contains(trimmed)) {
            return Optional.empty();
        }
        String mapped = rules.get(type).get(trimmed);
        if (mapped != null) {
            return Optional.of(mapped);
        }
        String fallback = defaultFallbacks.get(type);
        return fallback == null ? Optional.empty() : Optional.of(fallback);
    }

    /**
     * Inbound (HYC -> LANS) unit resolution.
     * <ul>
     *   <li>an explicitly disabled HYC unit key is never mapped: the original
     *       (trimmed) unit name is kept and neither a built-in rule nor the
     *       default fallback applies;</li>
     *   <li>otherwise an enabled rule for the key wins;</li>
     *   <li>otherwise the {@code isDefault} UNIT row, when one exists, is the
     *       fallback;</li>
     *   <li>otherwise the original trimmed unit name is kept.</li>
     * </ul>
     */
    public String resolveUnit(String hycUnitName) {
        if (hycUnitName == null) {
            return null;
        }
        String trimmed = hycUnitName.trim();
        Set<String> disabled = disabledKeys.get(HycMappingType.UNIT);
        if (disabled != null && disabled.contains(trimmed)) {
            return trimmed;
        }
        String mapped = rules.get(HycMappingType.UNIT).get(trimmed);
        if (mapped != null) {
            return mapped;
        }
        String fallback = defaultFallbacks.get(HycMappingType.UNIT);
        return fallback == null ? trimmed : fallback;
    }

    /**
     * Outbound (LANS -> HYC) unit resolution: the reverse of the enabled inbound UNIT rules.
     * <p>
     * <b>Strict:</b> the reverse mapping must be unique. When several HYC unit names map to the
     * same LANS name (for example 千克, 公斤 and kg for {@code kg}), the tenant must configure an
     * explicit rule naming the HYC unit of this book; guessing the first candidate risks a wrong
     * unit on a real voucher, so an ambiguous name is rejected with {@code AMBIGUOUS_UNIT_MAPPING}.
     * A LANS name no rule produces is sent unchanged.
     */
    public String resolveOutboundUnit(String lansUnitName) {
        if (lansUnitName == null) {
            return null;
        }
        String trimmed = lansUnitName.trim();
        List<String> candidates = unitKeysByLansValue.get(trimmed);
        if (candidates == null || candidates.isEmpty()) {
            return trimmed;
        }
        LinkedHashSet<String> distinct = new LinkedHashSet<>(candidates);
        if (distinct.size() > 1) {
            throw new HycSyncException(
                    "AMBIGUOUS_UNIT_MAPPING",
                    "LANS unit '" + trimmed + "' maps back to several HYC units " + distinct
                            + "; configure one explicit UNIT rule (hycKey = HYC unit name, lansValue = '" + trimmed + "')"
            );
        }
        return distinct.iterator().next();
    }

    /** Candidates of the reverse index, for diagnostics; the first item is what a unique rule resolves to. */
    public List<String> outboundUnitCandidates(String lansUnitName) {
        if (lansUnitName == null) {
            return List.of();
        }
        return unitKeysByLansValue.getOrDefault(lansUnitName.trim(), List.of());
    }

    public boolean isOrderStatusEligible(String hycOrderStatus) {
        if (hycOrderStatus == null) {
            return false;
        }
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

        // Official voucherStatusEnum: only EFFECTIVE orders are executable by default.
        // AUDITED stays for books still returning the legacy status.
        Map<String, String> orderStatus = new LinkedHashMap<>();
        orderStatus.put("EFFECTIVE", ELIGIBLE_ORDER_STATUS);
        orderStatus.put("AUDITED", ELIGIBLE_ORDER_STATUS);
        map.put(HycMappingType.ORDER_STATUS, Collections.unmodifiableMap(orderStatus));

        return map;
    }
}
