package com.moneytransfer.shared.money;

import com.moneytransfer.shared.error.InvalidRequestException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void takesTheScaleOfTheCurrency() {
        assertThat(Money.of(new BigDecimal("200"), "EUR").amount()).isEqualTo(new BigDecimal("200.00"));
        assertThat(Money.of(new BigDecimal("200.00"), "JPY").amount()).isEqualTo(new BigDecimal("200"));
        assertThat(Money.of(new BigDecimal("5"), "eur").currencyCode()).isEqualTo("EUR");
    }

    @Test
    void rejectsMoreDecimalsThanTheCurrencyHas() {
        assertThatThrownBy(() -> Money.of(new BigDecimal("1.001"), "EUR"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Amount can have at most 2 decimals for EUR");
        assertThatThrownBy(() -> Money.of(new BigDecimal("10.5"), "JPY"))
                .hasMessage("Amount can have at most 0 decimals for JPY");
    }

    @Test
    void rejectsUnknownAndUnsupportedCurrencies() {
        assertThatThrownBy(() -> Money.of(BigDecimal.ONE, "XYZ")).hasMessage("Unknown currency code XYZ");
        assertThatThrownBy(() -> Money.of(BigDecimal.ONE, "KWD")).hasMessage("Currency KWD is not supported");
    }

    @Test
    void arithmeticAndComparison() {
        Money ten = Money.of(BigDecimal.TEN, "EUR");
        Money three = Money.of(new BigDecimal("3.50"), "EUR");

        assertThat(ten.plus(three)).isEqualTo(Money.of(new BigDecimal("13.50"), "EUR"));
        assertThat(ten.minus(three)).isEqualTo(Money.of(new BigDecimal("6.50"), "EUR"));
        assertThat(ten.isGreaterThan(three)).isTrue();
        assertThat(three.isLessThan(ten)).isTrue();
    }

    @Test
    void neverMixesCurrencies() {
        assertThatThrownBy(() -> Money.of(BigDecimal.ONE, "EUR").plus(Money.of(BigDecimal.ONE, "USD")))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
