package com.moneytransfer.user.adapter.persistence;

import com.moneytransfer.user.application.port.UserRepository;
import com.moneytransfer.user.domain.DuplicateEmailException;
import com.moneytransfer.user.domain.User;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
class UserPersistenceAdapter implements UserRepository {

    private final UserJpaRepository jpa;

    UserPersistenceAdapter(UserJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public User save(User user) {
        try {
            // flush now so a duplicate email surfaces here, not later at commit
            return jpa.saveAndFlush(UserEntity.from(user)).toDomain();
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateEmailException(user.email());
        }
    }

    @Override
    public Optional<User> findById(long id) {
        return jpa.findById(id).map(UserEntity::toDomain);
    }
}
