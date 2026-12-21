package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;
import java.util.Set;

public enum HycRecordStatus {
    ENABLED(1),
    DISABLED(0);

    private static final Set<String> ENABLED_TOKENS = Set.of("ENABLED", "A", "启用", "TRUE", "1", "ACTIVE", "VALID");
    private static final Set<String> DISABLED_TOKENS = Set.of("DISABLED", "I", "停用", "禁用", "FALSE", "0", "INACTIVE", "INVALID");

    private final int lansStatus;

    HycRecordStatus(int lansStatus) {
        this.lansStatus = lansStatus;
    }

    public int toLansStatus() {
        return lansStatus;
    }

    /**
     * Accepts the official {@code statusEnum} shapes ("A"/"I", 启用/停用 labels) and the legacy
     * ENABLED/DISABLED tokens. Anything else is rejected explicitly – a status is never guessed.
     */
    public static HycRecordStatus parse(String raw, String fieldPath) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("MISSING_FIELD", fieldPath + " must not be blank");
        }
        String token = raw.trim().toUpperCase(Locale.ROOT);
        if (ENABLED_TOKENS.contains(token)) {
            return ENABLED;
        }
        if (DISABLED_TOKENS.contains(token)) {
            return DISABLED;
        }
        throw new HycBoundaryException("INVALID_STATUS", fieldPath + " must be ENABLED or DISABLED, got: " + raw);
    }
}
