package com.moneytransfer.transfer.application;

import com.moneytransfer.account.AccountApi;
import com.moneytransfer.account.AccountApi.LockedAccounts;
import com.moneytransfer.account.AccountView;
import com.moneytransfer.shared.error.InvalidRequestException;
import com.moneytransfer.transfer.TransferApi.TransferCommand;
import com.moneytransfer.transfer.application.port.ExchangeRatePort;
import com.moneytransfer.transfer.application.port.ExchangeRateUnavailableException;
import com.moneytransfer.transfer.application.port.TransferRepository;
import com.moneytransfer.transfer.domain.Transfer;
import com.moneytransfer.transfer.domain.TransferRejectedException;
import com.moneytransfer.transfer.domain.TransferStatus;
import com.moneytransfer.transfer.domain.rules.CrossCurrencyLimitRule;
import com.moneytransfer.transfer.domain.rules.DailyLimitRule;
import com.moneytransfer.transfer.domain.rules.SingleTransferLimitRule;
import com.moneytransfer.transfer.domain.rules.TransferRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Currency;
import java.util.List;

import static com.moneytransfer.transfer.domain.TransferFixtures.money;
import static com.moneytransfer.transfer.domain.TransferFixtures.rate;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * The application service in isolation: its ports (other module's contract, exchange rates,
 * storage) are mocked. Real wiring is covered by the integration tests.
 */
class TransferServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-12T15:30:00Z");
    private static final Instant MIDNIGHT = Instant.parse("2026-12-12T00:00:00Z");

    private final AccountApi accounts = mock(AccountApi.class);
    private final ExchangeRatePort exchangeRates = mock(ExchangeRatePort.class);
    private final TransferRepository transfers = mock(TransferRepository.class);
    private TransferService service;

    private final AccountView eurAccount = new AccountView(1, 10, "EUR", new BigDecimal("1000.00"), Instant.EPOCH);
    private final AccountView eurAccount2 = new AccountView(2, 20, "EUR", new BigDecimal("0.00"), Instant.EPOCH);
    private final AccountView usdAccount = new AccountView(3, 20, "USD", new BigDecimal("0.00"), Instant.EPOCH);

    @BeforeEach
    void setUp() {
        TransferRules rules = new TransferRules(List.of(
                new SingleTransferLimitRule(new BigDecimal("1000")),
                new DailyLimitRule(new BigDecimal("2500")),
                new CrossCurrencyLimitRule(new BigDecimal("500"))));
        service = new TransferService(accounts, exchangeRates, transfers, rules,
                mock(PlatformTransactionManager.class), Clock.fixed(NOW, ZoneOffset.UTC));

        when(accounts.get(1)).thenReturn(eurAccount);
        when(accounts.get(2)).thenReturn(eurAccount2);
        when(accounts.get(3)).thenReturn(usdAccount);
        when(transfers.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(transfers.sumSuccessfulOutgoingSince(anyLong(), any())).thenReturn(BigDecimal.ZERO);
    }

    @Test
    void sameCurrency_movesMoneyWithoutAskingForARate() {
        when(accounts.lockForTransfer(1, 2)).thenReturn(new LockedAccounts(eurAccount, eurAccount2));

        Transfer transfer = service.transfer(new TransferCommand(1, 2, new BigDecimal("200")));

        assertThat(transfer.isSuccessful()).isTrue();
        verify(accounts).applyTransfer(1, money("200", "EUR"), 2, money("200", "EUR"));
        verifyNoInteractions(exchangeRates);
    }

    @Test
    void crossCurrency_creditsTheConvertedAmount() {
        when(exchangeRates.currentRate(Currency.getInstance("EUR"), Currency.getInstance("USD")))
                .thenReturn(rate("EUR", "USD", "1.10"));
        when(accounts.lockForTransfer(1, 3)).thenReturn(new LockedAccounts(eurAccount, usdAccount));

        Transfer transfer = service.transfer(new TransferCommand(1, 3, new BigDecimal("100")));

        assertThat(transfer.received()).isEqualTo(money("110", "USD"));
        verify(accounts).applyTransfer(1, money("100", "EUR"), 3, money("110", "USD"));
    }

    @Test
    void rejected_storesTheFailedAttemptAndMovesNothing() {
        when(accounts.lockForTransfer(1, 2)).thenReturn(new LockedAccounts(eurAccount, eurAccount2));
        when(transfers.sumSuccessfulOutgoingSince(1, MIDNIGHT)).thenReturn(new BigDecimal("2000"));

        assertThatThrownBy(() -> service.transfer(new TransferCommand(1, 2, new BigDecimal("600"))))
                .isInstanceOf(TransferRejectedException.class)
                .hasMessage("Rules violated: Daily limit");

        verify(accounts, never()).applyTransfer(anyLong(), any(), anyLong(), any());
        assertThat(savedTransfer().status()).isEqualTo(TransferStatus.FAILED);
        verify(transfers).sumSuccessfulOutgoingSince(eq(1L), eq(MIDNIGHT)); // "today" = since UTC midnight
    }

    @Test
    void rateUnavailable_storesTheFailedAttemptAndRethrows() {
        when(exchangeRates.currentRate(any(), any())).thenThrow(new ExchangeRateUnavailableException("down"));

        assertThatThrownBy(() -> service.transfer(new TransferCommand(1, 3, new BigDecimal("100"))))
                .isInstanceOf(ExchangeRateUnavailableException.class);

        Transfer failed = savedTransfer();
        assertThat(failed.status()).isEqualTo(TransferStatus.FAILED);
        assertThat(failed.failureReason()).isEqualTo("down");
        verify(accounts, never()).lockForTransfer(anyLong(), anyLong());
    }

    @Test
    void sameAccount_isRejectedBeforeAnythingElse() {
        assertThatThrownBy(() -> service.transfer(new TransferCommand(1, 1, BigDecimal.TEN)))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("Source and target account must be different");
        verifyNoInteractions(accounts, exchangeRates, transfers);
    }

    private Transfer savedTransfer() {
        ArgumentCaptor<Transfer> captor = ArgumentCaptor.forClass(Transfer.class);
        verify(transfers).save(captor.capture());
        return captor.getValue();
    }
}
