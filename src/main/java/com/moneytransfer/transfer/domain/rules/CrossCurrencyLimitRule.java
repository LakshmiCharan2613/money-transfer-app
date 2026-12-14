package com.moneytransfer.transfer.domain.rules;

import com.moneytransfer.transfer.domain.TransferCandidate;

import java.math.BigDecimal;

/** Rejected when the currencies differ and the amount is more than the limit (500 by default). */
public record CrossCurrencyLimitRule(BigDecimal limit) implements TransferRule {

    @Override
    public String name() {
        return "Cross-currency limit";
    }

    @Override
    public boolean isViolatedBy(TransferCandidate transfer) {
        return transfer.isCrossCurrency() && transfer.amount().amount().compareTo(limit) > 0;
    }
}
