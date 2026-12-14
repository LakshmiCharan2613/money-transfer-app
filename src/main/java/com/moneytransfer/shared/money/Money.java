package com.moneytransfer.shared.money;

import com.moneytransfer.shared.error.InvalidRequestException;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.Objects;

/**
 * An amount in a currency. Immutable, and always carries the currency's own scale
 * (EUR 200 -> 200.00, JPY 200 -> 200), so two Money values compare cleanly.
 * Arithmetic between different currencies is refused - that needs an exchange rate.
 */
public record Money(BigDecimal amount, Currency currency) {

    public Money {
        Objects.requireNonNull(amount, "amount is required");
        Objects.requireNonNull(currency, "currency is required");
        int decimals = currency.getDefaultFractionDigits();
        if (decimals < 0 || decimals > 2) {
            // balances are stored with 2 decimals, so e.g. KWD (3 decimals) is not supported
            throw new InvalidRequestException("Currency " + currency.getCurrencyCode() + " is not supported");
        }
        if (amount.stripTrailingZeros().scale() > decimals) {
            throw new InvalidRequestException("Amount can have at most " + decimals
                    + " decimals for " + currency.getCurrencyCode());
        }
        amount = amount.setScale(decimals);
    }

    public static Money of(BigDecimal amount, String currencyCode) {
        return new Money(amount, currencyOf(currencyCode));
    }

    public static Money zero(Currency currency) {
        return new Money(BigDecimal.ZERO, currency);
    }

    public static Currency currencyOf(String code) {
        try {
            return Currency.getInstance(code.trim().toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidRequestException("Unknown currency code " + code);
        }
    }

    public Money plus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.add(other.amount), currency);
    }

    public Money minus(Money other) {
        requireSameCurrency(other);
        return new Money(amount.subtract(other.amount), currency);
    }

    public boolean isPositive() {
        return amount.signum() > 0;
    }

    public boolean isNegative() {
        return amount.signum() < 0;
    }

    public boolean isGreaterThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) > 0;
    }

    public boolean isLessThan(Money other) {
        requireSameCurrency(other);
        return amount.compareTo(other.amount) < 0;
    }

    public String currencyCode() {
        return currency.getCurrencyCode();
    }

    private void requireSameCurrency(Money other) {
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException("Cannot combine " + currencyCode() + " with " + other.currencyCode());
        }
    }

    @Override
    public String toString() {
        return amount.toPlainString() + " " + currencyCode();
    }
}
