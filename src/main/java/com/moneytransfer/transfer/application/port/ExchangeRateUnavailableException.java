package com.moneytransfer.transfer.application.port;

import com.moneytransfer.shared.error.BusinessException;
import com.moneytransfer.shared.error.ErrorType;

public class ExchangeRateUnavailableException extends BusinessException {

    public ExchangeRateUnavailableException(String message) {
        super(ErrorType.UNAVAILABLE, message);
    }

    public ExchangeRateUnavailableException(String message, Throwable cause) {
        super(ErrorType.UNAVAILABLE, message, cause);
    }
}
