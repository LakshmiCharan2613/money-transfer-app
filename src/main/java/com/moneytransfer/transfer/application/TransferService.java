package com.moneytransfer.transfer.application;

import com.moneytransfer.account.AccountApi;
import com.moneytransfer.account.AccountApi.LockedAccounts;
import com.moneytransfer.account.AccountView;
import com.moneytransfer.shared.error.InvalidRequestException;
import com.moneytransfer.shared.error.NotFoundException;
import com.moneytransfer.shared.money.Money;
import com.moneytransfer.transfer.TransferApi;
import com.moneytransfer.transfer.application.port.ExchangeRatePort;
import com.moneytransfer.transfer.application.port.ExchangeRateUnavailableException;
import com.moneytransfer.transfer.application.port.TransferRepository;
import com.moneytransfer.transfer.domain.ExchangeRate;
import com.moneytransfer.transfer.domain.Transfer;
import com.moneytransfer.transfer.domain.TransferCandidate;
import com.moneytransfer.transfer.domain.TransferRejectedException;
import com.moneytransfer.transfer.domain.rules.TransferRules;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Currency;
import java.util.List;

/**
 * Orchestrates a transfer. Decisions are made by the domain (Transfer, TransferRules);
 * this class only fetches what they need, sets the transaction boundary and stores the outcome.
 *
 *  1. cheap checks without locks: different accounts, both exist, amount valid for the currency
 *  2. cross-currency: get the rate - before the transaction, so no row lock waits on HTTP
 *  3. one transaction: lock both accounts, read today's total, let the domain decide,
 *     move the money if it succeeded, store the transfer (SUCCESS or FAILED)
 *  4. after commit: a FAILED outcome becomes a 422 for the client - the FAILED row is already saved
 */
@Service
class TransferService implements TransferApi {

    private final AccountApi accounts;
    private final ExchangeRatePort exchangeRates;
    private final TransferRepository transfers;
    private final TransferRules rules;
    private final TransactionTemplate transaction;
    private final Clock clock;

    TransferService(AccountApi accounts, ExchangeRatePort exchangeRates, TransferRepository transfers,
                    TransferRules rules, PlatformTransactionManager transactionManager, Clock clock) {
        this.accounts = accounts;
        this.exchangeRates = exchangeRates;
        this.transfers = transfers;
        this.rules = rules;
        this.transaction = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    @Override
    public Transfer transfer(TransferCommand command) {
        long sourceId = command.sourceAccountId();
        long targetId = command.targetAccountId();
        if (sourceId == targetId) {
            throw new InvalidRequestException("Source and target account must be different");
        }
        AccountView source = accounts.get(sourceId);
        AccountView target = accounts.get(targetId);
        Money amount = Money.of(command.amount(), source.currency());
        Currency targetCurrency = Money.currencyOf(target.currency());

        ExchangeRate rate = null;
        if (!amount.currency().equals(targetCurrency)) {
            try {
                rate = exchangeRates.currentRate(amount.currency(), targetCurrency);
            } catch (ExchangeRateUnavailableException e) {
                // the customer did try to send money, so it belongs in the history
                transfers.save(Transfer.failed(sourceId, targetId, amount, targetCurrency, e.getMessage(), now()));
                throw e;
            }
        }

        ExchangeRate usedRate = rate;
        Transfer result = transaction.execute(status -> executeLocked(sourceId, targetId, amount, usedRate));
        if (!result.isSuccessful()) {
            throw new TransferRejectedException(result.failureReason());
        }
        return result;
    }

    private Transfer executeLocked(long sourceId, long targetId, Money amount, ExchangeRate rate) {
        LockedAccounts locked = accounts.lockForTransfer(sourceId, targetId);
        Currency currency = amount.currency();

        TransferCandidate candidate = new TransferCandidate(
                sourceId,
                targetId,
                amount,
                new Money(locked.source().balance(), currency),
                Money.currencyOf(locked.target().currency()),
                new Money(transfers.sumSuccessfulOutgoingSince(sourceId, startOfToday()), currency),
                rate);

        Transfer transfer = Transfer.attempt(candidate, rules, now());
        if (transfer.isSuccessful()) {
            accounts.applyTransfer(sourceId, transfer.sent(), targetId, transfer.received());
        }
        return transfers.save(transfer);
    }

    @Override
    @Transactional(readOnly = true)
    public Transfer get(long transferId) {
        return transfers.findById(transferId).orElseThrow(() -> new NotFoundException("Transfer", transferId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Transfer> history(long accountId) {
        accounts.get(accountId); // 404 for an unknown account rather than an empty list
        return transfers.findHistory(accountId);
    }

    private Instant now() {
        return Instant.now(clock);
    }

    private Instant startOfToday() {
        return LocalDate.now(clock).atStartOfDay(clock.getZone()).toInstant();
    }
}
