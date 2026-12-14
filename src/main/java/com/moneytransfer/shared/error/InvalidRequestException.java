package com.moneytransfer.shared.error;

public class InvalidRequestException extends BusinessException {

    public InvalidRequestException(String message) {
        super(ErrorType.INVALID_REQUEST, message);
    }
}
