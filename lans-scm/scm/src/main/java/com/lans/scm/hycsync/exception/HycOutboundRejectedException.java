package com.lans.scm.hycsync.exception;

/**
 * The platform explicitly refused the outbound (HTTP 4xx other than 408, or a 2xx envelope with
 * {@code success=false}). The bill was not created; the write-back is FAILED and may be retried
 * after a controlled fix.
 */
public class HycOutboundRejectedException extends HycSyncException {
    public HycOutboundRejectedException(String code, String message) {
        super(code, message);
    }

    public HycOutboundRejectedException(String code, String message, Throwable cause) {
        super(code, message, cause);
    }
}
