package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;

public enum HycRecordStatus {
    ENABLED(1),
    DISABLED(0);

    private final int lansStatus;

    HycRecordStatus(int lansStatus) {
        this.lansStatus = lansStatus;
    }

    public int toLansStatus() {
        return lansStatus;
    }

    public static HycRecordStatus parse(String raw, String fieldPath) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("MISSING_FIELD", fieldPath + " must not be blank");
        }
        try {
            return HycRecordStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new HycBoundaryException("INVALID_STATUS", fieldPath + " must be ENABLED or DISABLED, got: " + raw);
        }
    }
}
