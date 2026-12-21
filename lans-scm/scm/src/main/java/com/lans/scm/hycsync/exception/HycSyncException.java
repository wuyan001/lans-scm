package com.lans.scm.hycsync.exception;

public class HycSyncException extends RuntimeException {
    private final String code;

    public HycSyncException(String code, String message) {
        super(message);
        this.code = code;
    }

    public HycSyncException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
