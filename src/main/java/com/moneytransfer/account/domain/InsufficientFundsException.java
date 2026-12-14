package com.moneytransfer.account.domain;

import com.moneytransfer.shared.error.BusinessException;
import com.moneytransfer.shared.error.ErrorType;
import com.moneytransfer.shared.money.Money;

public class InsufficientFundsException extends BusinessException {

    public InsufficientFundsException(Long accountId, Money balance, Money requested) {
        super(ErrorType.REJECTED, "Insufficient balance: account " + accountId + " has " + balance
                + ", tried to withdraw " + requested);
    }
}
