package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;

public enum HycAdapterMode {
    REAL,
    FAKE;

    public static HycAdapterMode parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("INVALID_ADAPTER_MODE", "adapterMode must not be blank");
        }
        try {
            return HycAdapterMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new HycBoundaryException("INVALID_ADAPTER_MODE", "Unsupported adapterMode: " + raw);
        }
    }
}
