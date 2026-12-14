package com.moneytransfer.user.application;

import com.moneytransfer.shared.error.NotFoundException;
import com.moneytransfer.user.UserApi;
import com.moneytransfer.user.UserView;
import com.moneytransfer.user.application.port.UserRepository;
import com.moneytransfer.user.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
class UserService implements UserApi {

    private final UserRepository users;
    private final Clock clock;

    UserService(UserRepository users, Clock clock) {
        this.users = users;
        this.clock = clock;
    }

    @Override
    @Transactional
    public UserView register(String name, String email) {
        // no "exists?" query first: the unique constraint is the single source of truth
        // (a check-then-insert would race anyway); the adapter translates the violation.
        return toView(users.save(User.register(name, email, Instant.now(clock))));
    }

    @Override
    @Transactional(readOnly = true)
    public UserView get(long userId) {
        return users.findById(userId).map(UserService::toView)
                .orElseThrow(() -> new NotFoundException("User", userId));
    }

    private static UserView toView(User user) {
        return new UserView(user.id(), user.name(), user.email(), user.createdAt());
    }
}
