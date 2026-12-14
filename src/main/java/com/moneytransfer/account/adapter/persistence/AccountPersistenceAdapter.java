package com.moneytransfer.account.adapter.persistence;

import com.moneytransfer.account.application.port.AccountRepository;
import com.moneytransfer.account.domain.Account;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
class AccountPersistenceAdapter implements AccountRepository {

    private final AccountJpaRepository jpa;

    AccountPersistenceAdapter(AccountJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Account save(Account account) {
        return jpa.save(AccountEntity.from(account)).toDomain();
    }

    @Override
    public Optional<Account> findById(long id) {
        return jpa.findById(id).map(AccountEntity::toDomain);
    }

    @Override
    public List<Account> findByUserId(long userId) {
        return jpa.findByUserIdOrderByIdAsc(userId).stream().map(AccountEntity::toDomain).toList();
    }

    @Override
    public List<Account> lockAll(List<Long> ids) {
        return jpa.findAllByIdForUpdate(ids).stream().map(AccountEntity::toDomain).toList();
    }
}
