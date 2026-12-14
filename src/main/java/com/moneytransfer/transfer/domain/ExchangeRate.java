package com.moneytransfer.transfer.domain;

import com.moneytransfer.shared.money.Money;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * "1 {from} = {rate} {to}". Kept on every cross-currency transfer so the numbers
 * can still be explained after the market has moved.
 */
public record ExchangeRate(Currency from, Currency to, BigDecimal rate) {

    /** Stored with 6 decimals - more than enough for ECB reference rates. */
    public static final int SCALE = 6;

    public ExchangeRate {
        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        if (rate == null || rate.signum() <= 0) {
            throw new IllegalArgumentException("Exchange rate must be positive");
        }
        rate = rate.setScale(SCALE, RoundingMode.HALF_EVEN);
    }

    /**
     * Rounded to the target currency's decimals with banker's rounding (HALF_EVEN), which
     * avoids the small upward drift HALF_UP gives over many conversions.
     */
    public Money convert(Money money) {
        if (!money.currency().equals(from)) {
            throw new IllegalArgumentException("Rate is for " + from + ", got " + money.currencyCode());
        }
        BigDecimal converted = money.amount().multiply(rate)
                .setScale(to.getDefaultFractionDigits(), RoundingMode.HALF_EVEN);
        return new Money(converted, to);
    }
}
