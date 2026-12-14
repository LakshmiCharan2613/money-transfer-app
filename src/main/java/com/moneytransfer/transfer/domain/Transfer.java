package com.moneytransfer.transfer.domain;

import com.moneytransfer.shared.money.Money;
import com.moneytransfer.transfer.domain.rules.TransferRules;

import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.Objects;

/**
 * One transfer attempt - the aggregate of this module. It decides, from a {@link TransferCandidate},
 * whether the transfer succeeds and what the target receives. Written once, never changed.
 */
public final class Transfer {

    private final Long id;
    private final long sourceAccountId;
    private final long targetAccountId;
    private final Money sent;
    private final Currency targetCurrency;
    private final Money received;          // null when failed
    private final ExchangeRate exchangeRate; // null when no conversion took place
    private final TransferStatus status;
    private final String failureReason;    // null when successful
    private final Instant createdAt;

    private Transfer(Long id, long sourceAccountId, long targetAccountId, Money sent, Currency targetCurrency,
                     Money received, ExchangeRate exchangeRate, TransferStatus status, String failureReason,
                     Instant createdAt) {
        this.id = id;
        this.sourceAccountId = sourceAccountId;
        this.targetAccountId = targetAccountId;
        this.sent = Objects.requireNonNull(sent);
        this.targetCurrency = Objects.requireNonNull(targetCurrency);
        this.received = received;
        this.exchangeRate = exchangeRate;
        this.status = Objects.requireNonNull(status);
        this.failureReason = failureReason;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /** Applies the rules and the balance check; returns a SUCCESS or FAILED transfer. Never throws for a "no". */
    public static Transfer attempt(TransferCandidate candidate, TransferRules rules, Instant now) {
        List<String> violations = rules.violatedBy(candidate);
        if (!violations.isEmpty()) {
            return failed(candidate.sourceAccountId(), candidate.targetAccountId(), candidate.amount(),
                    candidate.targetCurrency(), "Rules violated: " + String.join(", ", violations), now);
        }
        if (candidate.sourceBalance().isLessThan(candidate.amount())) {
            return failed(candidate.sourceAccountId(), candidate.targetAccountId(), candidate.amount(),
                    candidate.targetCurrency(), "Insufficient balance: account " + candidate.sourceAccountId()
                            + " has " + candidate.sourceBalance() + ", tried to send " + candidate.amount(), now);
        }
        ExchangeRate rate = candidate.exchangeRate();
        if (candidate.isCrossCurrency() && rate == null) {
            throw new IllegalStateException("A cross-currency transfer needs an exchange rate");
        }
        Money received = candidate.isCrossCurrency() ? rate.convert(candidate.amount()) : candidate.amount();
        return new Transfer(null, candidate.sourceAccountId(), candidate.targetAccountId(), candidate.amount(),
                candidate.targetCurrency(), received, candidate.isCrossCurrency() ? rate : null,
                TransferStatus.SUCCESS, null, now);
    }

    /** A transfer that could not happen, e.g. because no exchange rate was available. */
    public static Transfer failed(long sourceAccountId, long targetAccountId, Money sent, Currency targetCurrency,
                                  String reason, Instant now) {
        return new Transfer(null, sourceAccountId, targetAccountId, sent, targetCurrency, null, null,
                TransferStatus.FAILED, reason, now);
    }

    /** Rebuilds a stored transfer. */
    public static Transfer restore(long id, long sourceAccountId, long targetAccountId, Money sent,
                                   Currency targetCurrency, Money received, ExchangeRate exchangeRate,
                                   TransferStatus status, String failureReason, Instant createdAt) {
        return new Transfer(id, sourceAccountId, targetAccountId, sent, targetCurrency, received, exchangeRate,
                status, failureReason, createdAt);
    }

    public boolean isSuccessful() {
        return status == TransferStatus.SUCCESS;
    }

    public boolean isOutgoingFor(long accountId) {
        return sourceAccountId == accountId;
    }

    public Long id() {
        return id;
    }

    public long sourceAccountId() {
        return sourceAccountId;
    }

    public long targetAccountId() {
        return targetAccountId;
    }

    public Money sent() {
        return sent;
    }

    public Currency targetCurrency() {
        return targetCurrency;
    }

    public Money received() {
        return received;
    }

    public ExchangeRate exchangeRate() {
        return exchangeRate;
    }

    public TransferStatus status() {
        return status;
    }

    public String failureReason() {
        return failureReason;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
