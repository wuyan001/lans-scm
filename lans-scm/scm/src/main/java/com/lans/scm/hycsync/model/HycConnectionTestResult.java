package com.lans.scm.hycsync.model;

public record HycConnectionTestResult(
        boolean ok,
        long latencyMs,
        String message,
        HycAdapterMode adapterMode
) {
}
