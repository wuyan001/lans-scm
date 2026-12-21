package com.lans.scm.hycsync.service;

import java.util.LinkedHashMap;
import java.util.Map;

public record HycSyncSummary(
        int synced,
        int skipped,
        int failed,
        int verifyRequired
) {
    public static HycSyncSummary empty() {
        return new HycSyncSummary(0, 0, 0, 0);
    }

    public HycSyncSummary plusSynced() {
        return new HycSyncSummary(synced + 1, skipped, failed, verifyRequired);
    }

    public HycSyncSummary plusSkipped() {
        return new HycSyncSummary(synced, skipped + 1, failed, verifyRequired);
    }

    public HycSyncSummary plusFailed() {
        return new HycSyncSummary(synced, skipped, failed + 1, verifyRequired);
    }

    public HycSyncSummary plusVerifyRequired() {
        return new HycSyncSummary(synced, skipped, failed, verifyRequired + 1);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("synced", synced);
        map.put("skipped", skipped);
        map.put("failed", failed);
        map.put("verifyRequired", verifyRequired);
        return map;
    }
}
