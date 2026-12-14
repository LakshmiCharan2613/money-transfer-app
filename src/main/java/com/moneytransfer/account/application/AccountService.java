package com.moneytransfer.account.application;

import com.moneytransfer.account.AccountApi;
import com.moneytransfer.account.AccountView;
import com.moneytransfer.account.application.port.AccountRepository;
import com.moneytransfer.account.domain.Account;
import com.moneytransfer.shared.error.NotFoundException;
import com.moneytransfer.shared.money.Money;
import com.moneytransfer.user.UserApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

@Service
class AccountService implements AccountApi {

    private final AccountRepository accounts;
    private final UserApi users;
    private final Clock clock;

    AccountService(AccountRepository accounts, UserApi users, Clock clock) {
        this.accounts = accounts;
        this.users = users;
        this.clock = clock;
    }

    @Override
    @Transactional
    public AccountView open(long userId, String currency, BigDecimal openingBalance) {
        users.get(userId); // 404 if the user does not exist - through the user module's contract
        Money opening = Money.of(openingBalance == null ? BigDecimal.ZERO : openingBalance, currency);
        return toView(accounts.save(Account.open(userId, opening, Instant.now(clock))));
    }

    @Override
    @Transactional(readOnly = true)
    public AccountView get(long accountId) {
        return toView(find(accountId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<AccountView> listForUser(long userId) {
        users.get(userId);
        return accounts.findByUserId(userId).stream().map(AccountService::toView).toList();
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public LockedAccounts lockForTransfer(long sourceAccountId, long targetAccountId) {
        List<Account> locked = accounts.lockAll(List.of(sourceAccountId, targetAccountId));
        return new LockedAccounts(toView(pick(locked, sourceAccountId)), toView(pick(locked, targetAccountId)));
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void applyTransfer(long sourceAccountId, Money debit, long targetAccountId, Money credit) {
        Account source = find(sourceAccountId);
        Account target = find(targetAccountId);
        source.withdraw(debit);
        target.deposit(credit);
        accounts.save(source);
        accounts.save(target);
    }

    private Account find(long accountId) {
        return accounts.findById(accountId).orElseThrow(() -> new NotFoundException("Account", accountId));
    }

    private static Account pick(List<Account> accounts, long id) {
        return accounts.stream().filter(a -> a.id() == id).findFirst()
                .orElseThrow(() -> new NotFoundException("Account", id));
    }

    private static AccountView toView(Account account) {
        return new AccountView(account.id(), account.userId(), account.currency().getCurrencyCode(),
                account.balance().amount(), account.createdAt());
    }
}
