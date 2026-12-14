package com.moneytransfer.transfer.adapter.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moneytransfer.transfer.domain.Transfer;
import com.moneytransfer.transfer.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** One history line, seen from the account being viewed. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record TransferHistoryItem(
        Long transferId,
        Direction direction,
        long counterpartyAccountId,
        BigDecimal amountSent,
        String sentCurrency,
        BigDecimal amountReceived,
        String receivedCurrency,
        BigDecimal exchangeRate,
        TransferStatus status,
        String failureReason,
        Instant createdAt) {

    enum Direction { OUTGOING, INCOMING }

    static TransferHistoryItem from(Transfer t, long viewingAccountId) {
        boolean outgoing = t.isOutgoingFor(viewingAccountId);
        return new TransferHistoryItem(
                t.id(),
                outgoing ? Direction.OUTGOING : Direction.INCOMING,
                outgoing ? t.targetAccountId() : t.sourceAccountId(),
                t.sent().amount(), t.sent().currencyCode(),
                t.received() == null ? null : t.received().amount(), t.targetCurrency().getCurrencyCode(),
                t.exchangeRate() == null ? null : t.exchangeRate().rate(),
                t.status(), t.failureReason(), t.createdAt());
    }
}
