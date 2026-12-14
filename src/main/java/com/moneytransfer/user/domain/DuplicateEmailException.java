package com.moneytransfer.user.domain;

import com.moneytransfer.shared.error.BusinessException;
import com.moneytransfer.shared.error.ErrorType;

public class DuplicateEmailException extends BusinessException {

    public DuplicateEmailException(String email) {
        super(ErrorType.CONFLICT, "A user with email " + email + " already exists");
    }
}
