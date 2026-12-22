package com.lans.scm.hycsync.model;

/**
 * Outbound write-back state machine.
 * <pre>
 * PROCESSING      claimed, request frozen but not yet sent      – re-claimable once the lease expired
 * SENDING         frozen request handed to the HTTP layer       – never re-sent automatically
 * SUCCESS         reliable success acknowledged (data.id)       – never re-sent
 * FAILED          local pre-check failed or explicit rejection  – retryable after a controlled fix
 * VERIFY_REQUIRED outcome unknown (5xx, timeout, crash, ...)    – NEVER re-sent automatically or directly
 * SKIPPED         not eligible (gate / source / status)         – not retried
 * </pre>
 */
public enum HycSyncStatus {
    PROCESSING,
    SENDING,
    SUCCESS,
    FAILED,
    VERIFY_REQUIRED,
    SKIPPED
}
