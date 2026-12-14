package com.moneytransfer.account.application.port;

import com.moneytransfer.account.domain.Account;

import java.util.List;
import java.util.Optional;

/** Outbound port: how the account module stores accounts. */
public interface AccountRepository {

    Account save(Account account);

    Optional<Account> findById(long id);

    List<Account> findByUserId(long userId);

    /** Loads and row-locks the given accounts, in ascending id order. */
    List<Account> lockAll(List<Long> ids);
}
