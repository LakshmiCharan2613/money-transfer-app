package com.moneytransfer.transfer.adapter.web;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.moneytransfer.transfer.domain.Transfer;
import com.moneytransfer.transfer.domain.TransferStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** exchangeRate is omitted when no conversion happened, failureReason when the transfer succeeded. */
@JsonInclude(JsonInclude.Include.NON_NULL)
record TransferResponse(
        Long transferId,
        TransferStatus status,
        long sourceAccountId,
        long targetAccountId,
        BigDecimal amountSent,
        String sentCurrency,
        BigDecimal amountReceived,
        String receivedCurrency,
        BigDecimal exchangeRate,
        String failureReason,
        Instant createdAt) {

    static TransferResponse from(Transfer t) {
        return new TransferResponse(
                t.id(), t.status(), t.sourceAccountId(), t.targetAccountId(),
                t.sent().amount(), t.sent().currencyCode(),
                t.received() == null ? null : t.received().amount(), t.targetCurrency().getCurrencyCode(),
                t.exchangeRate() == null ? null : t.exchangeRate().rate(),
                t.failureReason(), t.createdAt());
    }
}
