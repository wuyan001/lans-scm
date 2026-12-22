package com.lans.scm.hycsync.model;

import com.lans.scm.hycsync.exception.HycBoundaryException;

import java.util.Locale;

/**
 * How the Chanjet openToken is obtained for an enterprise self-built app.
 * <ul>
 *   <li>{@code TICKET} – Token security level "high": certificate + appTicket pushed by the platform.</li>
 *   <li>{@code CERTIFICATE} – level "medium"/"low": certificate only (plus the egress IP allow-list).</li>
 *   <li>{@code STATIC} – a token already held by the operator (diagnostics / controlled transition only).</li>
 *   <li>{@code AUTO} – derived from the configured credentials; an incomplete combination is rejected
 *       before any request instead of silently degrading.</li>
 * </ul>
 */
public enum HycTokenMode {
    AUTO,
    TICKET,
    CERTIFICATE,
    STATIC;

    public static HycTokenMode parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new HycBoundaryException("INVALID_TOKEN_MODE", "tokenMode must not be blank");
        }
        try {
            return HycTokenMode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new HycBoundaryException("INVALID_TOKEN_MODE", "Unsupported tokenMode: " + raw);
        }
    }

    public static HycTokenMode parseOrDefault(String raw, HycTokenMode fallback) {
        return raw == null || raw.isBlank() ? fallback : parse(raw);
    }
}
