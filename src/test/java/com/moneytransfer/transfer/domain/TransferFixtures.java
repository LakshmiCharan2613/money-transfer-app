package com.moneytransfer.transfer.domain;

import com.moneytransfer.shared.money.Money;

import java.math.BigDecimal;
import java.util.Currency;

/** Small builders so tests read like the examples in the assignment. */
public final class TransferFixtures {

    private TransferFixtures() {
    }

    public static Money money(String amount, String currency) {
        return Money.of(new BigDecimal(amount), currency);
    }

    public static ExchangeRate rate(String from, String to, String rate) {
        return new ExchangeRate(Currency.getInstance(from), Currency.getInstance(to), new BigDecimal(rate));
    }

    /** EUR source with a balance of 5,000 and nothing sent today. */
    public static TransferCandidate candidate(String amount, String targetCurrency) {
        return candidate(amount, targetCurrency, "5000", "0");
    }

    public static TransferCandidate candidate(String amount, String targetCurrency, String balance, String sentToday) {
        ExchangeRate rate = "EUR".equals(targetCurrency) ? null : rate("EUR", targetCurrency, "1.10");
        return new TransferCandidate(1L, 2L, money(amount, "EUR"), money(balance, "EUR"),
                Currency.getInstance(targetCurrency), money(sentToday, "EUR"), rate);
    }
}
