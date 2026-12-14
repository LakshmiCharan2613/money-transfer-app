package com.moneytransfer.transfer.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static com.moneytransfer.transfer.domain.TransferFixtures.money;
import static com.moneytransfer.transfer.domain.TransferFixtures.rate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExchangeRateTest {

    @Test
    void roundsToTheTargetCurrencyWithBankersRounding() {
        assertThat(rate("EUR", "USD", "1.0825").convert(money("33.33", "EUR"))).isEqualTo(money("36.08", "USD"));
        assertThat(rate("EUR", "USD", "0.1").convert(money("1.25", "EUR"))).isEqualTo(money("0.12", "USD"));
        assertThat(rate("EUR", "USD", "0.1").convert(money("1.35", "EUR"))).isEqualTo(money("0.14", "USD"));
        assertThat(rate("EUR", "JPY", "162.37").convert(money("10", "EUR"))).isEqualTo(money("1624", "JPY"));
    }

    @Test
    void onlyConvertsItsOwnSourceCurrency() {
        assertThatThrownBy(() -> rate("EUR", "USD", "1.1").convert(money("1", "GBP")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void mustBePositive() {
        assertThatThrownBy(() -> new ExchangeRate(Currency.getInstance("EUR"), Currency.getInstance("USD"), BigDecimal.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
