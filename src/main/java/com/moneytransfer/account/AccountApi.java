package com.moneytransfer.account;

import com.moneytransfer.shared.money.Money;

import java.math.BigDecimal;
import java.util.List;

/**
 * The account module's contract - its inbound port, used by its own web adapter and by the
 * transfer module. Nothing outside this module touches Account, its repository or its tables.
 */
public interface AccountApi {

    AccountView open(long userId, String currency, BigDecimal openingBalance);

    /** @throws com.moneytransfer.shared.error.NotFoundException if there is no such account */
    AccountView get(long accountId);

    List<AccountView> listForUser(long userId);

    /**
     * Locks both accounts (SELECT ... FOR UPDATE, always in id order so two opposite transfers
     * cannot deadlock) and returns their current state. Must run inside the caller's transaction;
     * the locks are held until it commits.
     */
    LockedAccounts lockForTransfer(long sourceAccountId, long targetAccountId);

    /** Debits the source and credits the target. Must run in the transaction that locked them. */
    void applyTransfer(long sourceAccountId, Money debit, long targetAccountId, Money credit);

    record LockedAccounts(AccountView source, AccountView target) {
    }
}
