package com.moneytransfer.account.adapter.web;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

record OpenAccountRequest(
        @Schema(example = "EUR", description = "ISO-4217 currency code")
        @NotBlank @Pattern(regexp = "[A-Za-z]{3}", message = "must be a 3 letter ISO currency code")
        String currency,

        @Schema(example = "1000.00", description = "Optional, defaults to 0")
        @PositiveOrZero @Digits(integer = 15, fraction = 2, message = "must be a number with at most 2 decimals")
        BigDecimal openingBalance) {
}
