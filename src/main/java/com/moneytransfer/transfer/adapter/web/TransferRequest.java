package com.moneytransfer.transfer.adapter.web;

import com.moneytransfer.transfer.TransferApi.TransferCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

record TransferRequest(
        @NotNull Long sourceAccountId,
        @NotNull Long targetAccountId,

        @Schema(example = "200.00", description = "Amount in the currency of the source account")
        @NotNull @Positive @Digits(integer = 15, fraction = 2, message = "must be a number with at most 2 decimals")
        BigDecimal amount) {

    TransferCommand toCommand() {
        return new TransferCommand(sourceAccountId, targetAccountId, amount);
    }
}
