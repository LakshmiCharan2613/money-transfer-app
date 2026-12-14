package com.moneytransfer.shared.error;

public class NotFoundException extends BusinessException {

    public NotFoundException(String resource, Object id) {
        super(ErrorType.NOT_FOUND, resource + " " + id + " not found");
    }
}
