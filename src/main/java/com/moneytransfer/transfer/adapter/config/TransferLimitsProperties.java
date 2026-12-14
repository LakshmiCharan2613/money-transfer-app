package com.moneytransfer.transfer.adapter.config;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

/** transfer.limits.* in application.yml - limits change without a code change. */
@Validated
@ConfigurationProperties(prefix = "transfer.limits")
record TransferLimitsProperties(
        @NotNull @Positive BigDecimal singleTransfer,
        @NotNull @Positive BigDecimal daily,
        @NotNull @Positive BigDecimal crossCurrency) {
}
