package com.lans.scm.hycsync.exception;

public class HycBoundaryException extends RuntimeException {
    private final String code;

    public HycBoundaryException(String code, String message) {
        super(message);
        this.code = code;
    }

    public HycBoundaryException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
