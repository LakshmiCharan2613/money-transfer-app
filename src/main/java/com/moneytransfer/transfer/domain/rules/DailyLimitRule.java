package com.moneytransfer.transfer.domain.rules;

import com.moneytransfer.transfer.domain.TransferCandidate;

import java.math.BigDecimal;

/** Rejected when today's successful transfers of the source account, including this one, exceed the limit. */
public record DailyLimitRule(BigDecimal limit) implements TransferRule {

    @Override
    public String name() {
        return "Daily limit";
    }

    @Override
    public boolean isViolatedBy(TransferCandidate transfer) {
        return transfer.sentToday().plus(transfer.amount()).amount().compareTo(limit) > 0;
    }
}
