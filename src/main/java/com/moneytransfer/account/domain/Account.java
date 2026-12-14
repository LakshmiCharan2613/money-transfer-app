package com.moneytransfer.account.domain;

import com.moneytransfer.shared.error.InvalidRequestException;
import com.moneytransfer.shared.money.Money;

import java.time.Instant;
import java.util.Currency;
import java.util.Objects;

/**
 * An account holds money in exactly one currency and can never go below zero.
 * Those two invariants are enforced here, not in a service.
 */
public final class Account {

    private final Long id;
    private final long userId;
    private Money balance;
    private final Instant createdAt;

    private Account(Long id, long userId, Money balance, Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.balance = Objects.requireNonNull(balance);
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    public static Account open(long userId, Money openingBalance, Instant now) {
        if (openingBalance.isNegative()) {
            throw new InvalidRequestException("Opening balance cannot be negative");
        }
        return new Account(null, userId, openingBalance, now);
    }

    public static Account restore(long id, long userId, Money balance, Instant createdAt) {
        return new Account(id, userId, balance, createdAt);
    }

    public void withdraw(Money amount) {
        requireOwnCurrency(amount);
        if (balance.isLessThan(amount)) {
            throw new InsufficientFundsException(id, balance, amount);
        }
        balance = balance.minus(amount);
    }

    public void deposit(Money amount) {
        requireOwnCurrency(amount);
        balance = balance.plus(amount);
    }

    private void requireOwnCurrency(Money amount) {
        if (!amount.currency().equals(currency())) {
            throw new IllegalArgumentException("Account " + id + " holds " + currency().getCurrencyCode()
                    + ", got " + amount.currencyCode());
        }
    }

    public Long id() {
        return id;
    }

    public long userId() {
        return userId;
    }

    public Money balance() {
        return balance;
    }

    public Currency currency() {
        return balance.currency();
    }

    public Instant createdAt() {
        return createdAt;
    }
}
