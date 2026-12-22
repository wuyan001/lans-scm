package com.lans.scm.hycsync.exception;

/**
 * The outbound outcome is unknown: timeout, connection loss, HTTP 5xx/408, unreadable reply, or a
 * success envelope without {@code data.id}. The bill may already exist, so the write-back becomes
 * VERIFY_REQUIRED and must never be re-sent automatically or directly.
 */
public class HycOutboundUncertainException extends HycSyncException {
    public HycOutboundUncertainException(String code, String message) {
        super(code, message);
    }

    public HycOutboundUncertainException(String code, String message, Throwable cause) {
        super(code, message, cause);
    }
}
