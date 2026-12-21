package com.lans.scm.hycsync.mapping;

import com.lans.scm.common.MaterialTypes;
import com.lans.scm.common.SupplierType;
import com.lans.scm.hycsync.exception.HycBoundaryException;
import com.lans.scm.hycsync.model.HycMappingType;

import java.util.Set;
import java.util.TreeSet;

/**
 * Single parser for integer-coded mapping targets ({@code GOODS_USAGE},
 * {@code SUPPLIER_CLASS}). Config validation and runtime mapping both go
 * through it, so a value that passes validation can never fail later during
 * synchronization, and a comma-separated target is flattened the same way on
 * both sides.
 */
public final class HycCodeMappings {
    private static final Set<Integer> MATERIAL_TYPE_CODES = Set.of(
            MaterialTypes.PROCESSSELF,
            MaterialTypes.PROCESSOUT,
            MaterialTypes.SALE,
            MaterialTypes.PURCHASE,
            MaterialTypes.SALE_ATTACH,
            MaterialTypes.CUTPRODUCT
    );
    private static final Set<Integer> SUPPLIER_TYPE_CODES = Set.of(
            SupplierType.NORMAL,
            SupplierType.PSZX,
            SupplierType.ZB,
            SupplierType.TEMP
    );

    private HycCodeMappings() {
    }

    public static boolean isSupported(HycMappingType type, int code) {
        return switch (type) {
            case GOODS_USAGE -> MATERIAL_TYPE_CODES.contains(code);
            case SUPPLIER_CLASS -> SUPPLIER_TYPE_CODES.contains(code);
            default -> false;
        };
    }

    /**
     * Parses one integer or a comma-separated list of integers and returns the
     * codes sorted and de-duplicated.
     *
     * @throws HycBoundaryException {@code INVALID_MAPPING_VALUE} when a segment
     *                               is empty, not an integer, or not a constant
     *                               defined for the mapping type
     */
    public static TreeSet<Integer> parseCodes(HycMappingType type, String rawValue) {
        if (rawValue == null) {
            throw invalid(type, null, "must not be blank");
        }
        TreeSet<Integer> codes = new TreeSet<>();
        for (String segment : rawValue.split(",", -1)) {
            String trimmed = segment.trim();
            int code;
            try {
                code = Integer.parseInt(trimmed);
            } catch (NumberFormatException ex) {
                throw new HycBoundaryException(
                        "INVALID_MAPPING_VALUE",
                        type + " lansValue must be one integer or comma-separated integers, got: " + rawValue,
                        ex
                );
            }
            if (!isSupported(type, code)) {
                throw invalid(type, rawValue, "unsupported code " + code);
            }
            codes.add(code);
        }
        return codes;
    }

    /**
     * Like {@link #parseCodes} but rejects a list: mapping types that map to a
     * single code ({@code SUPPLIER_CLASS}) must not silently drop extra values.
     */
    public static int parseSingleCode(HycMappingType type, String rawValue) {
        TreeSet<Integer> codes = parseCodes(type, rawValue);
        if (codes.size() != 1) {
            throw invalid(type, rawValue, "must be exactly one code, got " + codes.size());
        }
        return codes.first();
    }

    private static HycBoundaryException invalid(HycMappingType type, String rawValue, String detail) {
        return new HycBoundaryException(
                "INVALID_MAPPING_VALUE",
                type + " lansValue " + detail + "; supported codes are "
                        + supportedCodes(type) + ". Got: " + rawValue
        );
    }

    private static Set<Integer> supportedCodes(HycMappingType type) {
        return type == HycMappingType.GOODS_USAGE ? MATERIAL_TYPE_CODES : SUPPLIER_TYPE_CODES;
    }
}
