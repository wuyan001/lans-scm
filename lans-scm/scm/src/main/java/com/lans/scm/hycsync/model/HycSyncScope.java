package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;

public enum HycSyncScope {
    ALL,
    MASTER,
    GOODS,
    SUPPLIER,
    WAREHOUSE,
    CUSTOMER,
    SALE_ORDER,
    SALE_OUTBOUND;

    public static HycSyncScope parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("INVALID_SYNC_SCOPE", "scope must not be blank");
        }
        try {
            return HycSyncScope.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new HycBoundaryException("INVALID_SYNC_SCOPE", "Unsupported sync scope: " + raw);
        }
    }
}
