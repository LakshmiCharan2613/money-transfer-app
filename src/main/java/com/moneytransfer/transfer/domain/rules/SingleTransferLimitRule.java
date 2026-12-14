package com.moneytransfer.transfer.domain.rules;

import com.moneytransfer.transfer.domain.TransferCandidate;

import java.math.BigDecimal;

/** Rejected when the amount is more than the limit (1,000 by default). */
public record SingleTransferLimitRule(BigDecimal limit) implements TransferRule {

    @Override
    public String name() {
        return "Single transfer limit";
    }

    @Override
    public boolean isViolatedBy(TransferCandidate transfer) {
        return transfer.amount().amount().compareTo(limit) > 0;
    }
}
