package com.moneytransfer.transfer.adapter.persistence;

import com.moneytransfer.transfer.application.port.TransferRepository;
import com.moneytransfer.transfer.domain.Transfer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Component
class TransferPersistenceAdapter implements TransferRepository {

    private final TransferJpaRepository jpa;

    TransferPersistenceAdapter(TransferJpaRepository jpa) {
        this.jpa = jpa;
    }

    @Override
    public Transfer save(Transfer transfer) {
        return jpa.save(TransferEntity.from(transfer)).toDomain();
    }

    @Override
    public Optional<Transfer> findById(long id) {
        return jpa.findById(id).map(TransferEntity::toDomain);
    }

    @Override
    public List<Transfer> findHistory(long accountId) {
        return jpa.findHistory(accountId).stream().map(TransferEntity::toDomain).toList();
    }

    @Override
    public BigDecimal sumSuccessfulOutgoingSince(long accountId, Instant since) {
        return jpa.sumSuccessfulOutgoingSince(accountId, since);
    }
}
