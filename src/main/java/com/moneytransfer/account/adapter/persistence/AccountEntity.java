package com.moneytransfer.account.adapter.persistence;

import com.moneytransfer.account.domain.Account;
import com.moneytransfer.shared.money.Money;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

/** Table mapping only - the behaviour is in the domain Account. Other modules refer to accounts by id. */
@Entity
@Table(name = "accounts")
class AccountEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected AccountEntity() {
    }

    static AccountEntity from(Account account) {
        AccountEntity entity = new AccountEntity();
        entity.id = account.id();
        entity.userId = account.userId();
        entity.currency = account.currency().getCurrencyCode();
        entity.balance = account.balance().amount();
        entity.createdAt = account.createdAt();
        return entity;
    }

    Account toDomain() {
        return Account.restore(id, userId, Money.of(balance, currency), createdAt);
    }
}
