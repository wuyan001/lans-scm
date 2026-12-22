package com.lans.scm.hycsync.model;

/**
 * Four-stage connection test result.
 *
 * @param stage       CONFIG, TOKEN, BOOK or PROBE – the last stage reached
 * @param errorCode   machine-readable failure code (null on success)
 * @param hint        operator-facing next step (Chinese)
 * @param bookVerified true only when the auxiliary book lookup found {@code tenant.id == bookId}
 */
public record HycConnectionTestResult(
        boolean ok,
        long latencyMs,
        String message,
        HycAdapterMode adapterMode,
        HycTokenMode tokenMode,
        String stage,
        String errorCode,
        String hint,
        Boolean bookVerified
) {
    public static HycConnectionTestResult ok(long latencyMs, HycAdapterMode mode, HycTokenMode tokenMode,
                                            String stage, String message, boolean bookVerified) {
        return new HycConnectionTestResult(true, latencyMs, message, mode, tokenMode, stage, null, null, bookVerified);
    }

    public static HycConnectionTestResult fail(long latencyMs, HycAdapterMode mode, HycTokenMode tokenMode,
                                               String stage, String errorCode, String message, String hint) {
        return new HycConnectionTestResult(false, latencyMs, message, mode, tokenMode, stage, errorCode, hint, null);
    }
}
