package com.moneytransfer.transfer.domain;

import com.moneytransfer.shared.error.BusinessException;
import com.moneytransfer.shared.error.ErrorType;

/** The request was valid but the transfer was refused (rules, balance). Becomes HTTP 422. */
public class TransferRejectedException extends BusinessException {

    public TransferRejectedException(String reason) {
        super(ErrorType.REJECTED, reason);
    }
}
