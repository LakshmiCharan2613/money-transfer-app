package com.moneytransfer.account.domain;

import com.moneytransfer.shared.error.InvalidRequestException;
import com.moneytransfer.shared.money.Money;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountTest {

    private static Money eur(String amount) {
        return Money.of(new BigDecimal(amount), "EUR");
    }

    private final Account account = Account.restore(1L, 7L, eur("100.00"), Instant.EPOCH);

    @Test
    void withdrawAndDeposit() {
        account.withdraw(eur("30.50"));
        account.deposit(eur("10"));

        assertThat(account.balance()).isEqualTo(eur("79.50"));
    }

    @Test
    void canSpendTheWholeBalanceButNeverMore() {
        assertThatThrownBy(() -> account.withdraw(eur("100.01")))
                .isInstanceOf(InsufficientFundsException.class);
        assertThat(account.balance()).isEqualTo(eur("100.00"));

        account.withdraw(eur("100"));
        assertThat(account.balance()).isEqualTo(eur("0"));
    }

    @Test
    void onlyAcceptsItsOwnCurrency() {
        assertThatThrownBy(() -> account.deposit(Money.of(BigDecimal.ONE, "USD")))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void cannotOpenWithANegativeBalance() {
        assertThatThrownBy(() -> Account.open(7L, eur("-1"), Instant.EPOCH))
                .isInstanceOf(InvalidRequestException.class);
    }
}
