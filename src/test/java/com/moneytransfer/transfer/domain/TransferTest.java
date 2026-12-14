package com.moneytransfer.transfer.domain;

import com.moneytransfer.transfer.domain.rules.CrossCurrencyLimitRule;
import com.moneytransfer.transfer.domain.rules.DailyLimitRule;
import com.moneytransfer.transfer.domain.rules.SingleTransferLimitRule;
import com.moneytransfer.transfer.domain.rules.TransferRules;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static com.moneytransfer.transfer.domain.TransferFixtures.candidate;
import static com.moneytransfer.transfer.domain.TransferFixtures.money;
import static com.moneytransfer.transfer.domain.TransferFixtures.rate;
import static org.assertj.core.api.Assertions.assertThat;

class TransferTest {

    private static final Instant NOW = Instant.parse("2026-12-12T10:00:00Z");

    private final TransferRules rules = new TransferRules(List.of(
            new SingleTransferLimitRule(new BigDecimal("1000")),
            new DailyLimitRule(new BigDecimal("2500")),
            new CrossCurrencyLimitRule(new BigDecimal("500"))));

    @Test
    void sameCurrency_receivesTheSameAmountWithoutRate() {
        Transfer transfer = Transfer.attempt(candidate("200", "EUR"), rules, NOW);

        assertThat(transfer.isSuccessful()).isTrue();
        assertThat(transfer.received()).isEqualTo(money("200", "EUR"));
        assertThat(transfer.exchangeRate()).isNull();
        assertThat(transfer.createdAt()).isEqualTo(NOW);
    }

    @Test
    void crossCurrency_convertsAndKeepsTheRate() {
        // Anna sends 100 EUR, 1 EUR = 1.10 USD, Ben receives 110 USD
        Transfer transfer = Transfer.attempt(candidate("100", "USD"), rules, NOW);

        assertThat(transfer.isSuccessful()).isTrue();
        assertThat(transfer.sent()).isEqualTo(money("100", "EUR"));
        assertThat(transfer.received()).isEqualTo(money("110", "USD"));
        assertThat(transfer.exchangeRate()).isEqualTo(rate("EUR", "USD", "1.10"));
    }

    @Test
    void brokenRules_failWithAllRuleNames() {
        Transfer transfer = Transfer.attempt(candidate("1200", "USD"), rules, NOW);

        assertThat(transfer.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(transfer.failureReason()).isEqualTo("Rules violated: Single transfer limit, Cross-currency limit");
        assertThat(transfer.received()).isNull();
        assertThat(transfer.exchangeRate()).isNull();
    }

    @Test
    void insufficientBalance_fails() {
        Transfer transfer = Transfer.attempt(candidate("50.01", "EUR", "50", "0"), rules, NOW);

        assertThat(transfer.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(transfer.failureReason())
                .isEqualTo("Insufficient balance: account 1 has 50.00 EUR, tried to send 50.01 EUR");
    }

    @Test
    void rulesAreReportedBeforeTheBalance() {
        Transfer transfer = Transfer.attempt(candidate("1200", "EUR", "10", "0"), rules, NOW);

        assertThat(transfer.failureReason()).isEqualTo("Rules violated: Single transfer limit");
    }
}
