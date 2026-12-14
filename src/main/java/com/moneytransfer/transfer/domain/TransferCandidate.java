package com.moneytransfer.transfer.domain;

import com.moneytransfer.shared.money.Money;

import java.util.Currency;

/**
 * Everything needed to decide on a transfer, read while both accounts are locked.
 *
 * @param amount       what is being sent, in the source currency
 * @param sentToday    today's successful transfers from the source account, excluding this one
 * @param exchangeRate null when both accounts use the same currency
 */
public record TransferCandidate(
        long sourceAccountId,
        long targetAccountId,
        Money amount,
        Money sourceBalance,
        Currency targetCurrency,
        Money sentToday,
        ExchangeRate exchangeRate) {

    public boolean isCrossCurrency() {
        return !amount.currency().equals(targetCurrency);
    }
}
