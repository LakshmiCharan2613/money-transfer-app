package com.moneytransfer.account;

import java.math.BigDecimal;
import java.time.Instant;

/** Read-only view of an account, shared with callers of {@link AccountApi}. */
public record AccountView(long id, long userId, String currency, BigDecimal balance, Instant createdAt) {
}
