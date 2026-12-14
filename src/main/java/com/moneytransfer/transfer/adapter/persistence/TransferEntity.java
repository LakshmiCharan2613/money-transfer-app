package com.moneytransfer.transfer.adapter.persistence;

import com.moneytransfer.shared.money.Money;
import com.moneytransfer.transfer.domain.ExchangeRate;
import com.moneytransfer.transfer.domain.Transfer;
import com.moneytransfer.transfer.domain.TransferStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;

/**
 * Table mapping for a transfer. Accounts are referenced by id only (no JPA relation),
 * which keeps the transfer module independent of the account module's tables.
 */
@Entity
@Table(name = "transfers")
class TransferEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_account_id", nullable = false)
    private long sourceAccountId;

    @Column(name = "target_account_id", nullable = false)
    private long targetAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "source_currency", nullable = false, length = 3)
    private String sourceCurrency;

    @Column(name = "received_amount", precision = 19, scale = 2)
    private BigDecimal receivedAmount;

    @Column(name = "target_currency", nullable = false, length = 3)
    private String targetCurrency;

    @Column(name = "exchange_rate", precision = 19, scale = 6)
    private BigDecimal exchangeRate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TransferStatus status;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected TransferEntity() {
    }

    static TransferEntity from(Transfer transfer) {
        TransferEntity entity = new TransferEntity();
        entity.id = transfer.id();
        entity.sourceAccountId = transfer.sourceAccountId();
        entity.targetAccountId = transfer.targetAccountId();
        entity.amount = transfer.sent().amount();
        entity.sourceCurrency = transfer.sent().currencyCode();
        entity.receivedAmount = transfer.received() == null ? null : transfer.received().amount();
        entity.targetCurrency = transfer.targetCurrency().getCurrencyCode();
        entity.exchangeRate = transfer.exchangeRate() == null ? null : transfer.exchangeRate().rate();
        entity.status = transfer.status();
        entity.failureReason = transfer.failureReason();
        entity.createdAt = transfer.createdAt();
        return entity;
    }

    Transfer toDomain() {
        Currency source = Currency.getInstance(sourceCurrency);
        Currency target = Currency.getInstance(targetCurrency);
        return Transfer.restore(id, sourceAccountId, targetAccountId,
                new Money(amount, source),
                target,
                receivedAmount == null ? null : new Money(receivedAmount, target),
                exchangeRate == null ? null : new ExchangeRate(source, target, exchangeRate),
                status, failureReason, createdAt);
    }
}
