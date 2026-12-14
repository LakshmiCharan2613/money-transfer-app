package com.moneytransfer.user.application.port;

import com.moneytransfer.user.domain.User;

import java.util.Optional;

/** Outbound port: how the user module stores users. Implemented by the persistence adapter. */
public interface UserRepository {

    /** @throws com.moneytransfer.user.domain.DuplicateEmailException if the email is taken */
    User save(User user);

    Optional<User> findById(long id);
}
