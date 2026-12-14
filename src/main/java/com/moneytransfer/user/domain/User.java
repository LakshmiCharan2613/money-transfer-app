package com.moneytransfer.user.domain;

import com.moneytransfer.shared.error.InvalidRequestException;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

/** A customer. Plain Java - persistence lives in the adapter. */
public final class User {

    private final Long id;
    private final String name;
    private final String email;
    private final Instant createdAt;

    private User(Long id, String name, String email, Instant createdAt) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    /** A new user; emails are stored trimmed and lower-case so "Anna@X.com" and "anna@x.com" are the same. */
    public static User register(String name, String email, Instant now) {
        if (name == null || name.isBlank()) {
            throw new InvalidRequestException("Name is required");
        }
        if (email == null || email.isBlank()) {
            throw new InvalidRequestException("Email is required");
        }
        return new User(null, name.trim(), email.trim().toLowerCase(Locale.ROOT), now);
    }

    /** Rebuilds a stored user. */
    public static User restore(long id, String name, String email, Instant createdAt) {
        return new User(id, name, email, createdAt);
    }

    public Long id() {
        return id;
    }

    public String name() {
        return name;
    }

    public String email() {
        return email;
    }

    public Instant createdAt() {
        return createdAt;
    }
}
