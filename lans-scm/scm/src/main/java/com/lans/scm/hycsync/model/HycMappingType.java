package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;

public enum HycMappingType {
    GOODS_USAGE,
    SUPPLIER_CLASS,
    WAREHOUSE_CLASS,
    UNIT,
    ORDER_STATUS;

    public static HycMappingType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("INVALID_MAPPING_TYPE", "mappingType must not be blank");
        }
        try {
            return HycMappingType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new HycBoundaryException("INVALID_MAPPING_TYPE", "Unsupported mappingType: " + raw);
        }
    }
}
