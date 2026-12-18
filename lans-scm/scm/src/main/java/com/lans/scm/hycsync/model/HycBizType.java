package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;

public enum HycBizType {
    GOODS,
    SUPPLIER,
    WAREHOUSE,
    CUSTOMER,
    SALE_ORDER,
    SALE_OUTBOUND;

    public static HycBizType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("INVALID_BIZ_TYPE", "bizType must not be blank");
        }
        try {
            return HycBizType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new HycBoundaryException("INVALID_BIZ_TYPE", "Unsupported bizType: " + raw);
        }
    }
}
