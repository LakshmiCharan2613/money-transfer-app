package com.moneytransfer.user;

import java.time.Instant;

/** Read-only view of a user, shared with callers of {@link UserApi}. */
public record UserView(long id, String name, String email, Instant createdAt) {
}
