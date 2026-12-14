package com.moneytransfer.shared.error;

/** Base for every expected failure. Modules extend it; the web layer only needs to know this class. */
public abstract class BusinessException extends RuntimeException {

    private final ErrorType type;

    protected BusinessException(ErrorType type, String message) {
        super(message);
        this.type = type;
    }

    protected BusinessException(ErrorType type, String message, Throwable cause) {
        super(message, cause);
        this.type = type;
    }

    public ErrorType type() {
        return type;
    }
}
