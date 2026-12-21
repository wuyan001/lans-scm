package com.lans.scm.hycsync.model;

public record HycConnectionSpec(
        String baseUrl,
        String bookId,
        String appKey,
        String appSecret,
        HycAdapterMode adapterMode,
        int timeoutMs,
        int maxRetries
) {
}
