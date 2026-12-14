package com.moneytransfer.transfer.adapter.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

interface TransferJpaRepository extends JpaRepository<TransferEntity, Long> {

    @Query("""
            select coalesce(sum(t.amount), 0) from TransferEntity t
            where t.sourceAccountId = :accountId
              and t.status = com.moneytransfer.transfer.domain.TransferStatus.SUCCESS
              and t.createdAt >= :since
            """)
    BigDecimal sumSuccessfulOutgoingSince(@Param("accountId") long accountId, @Param("since") Instant since);

    // a failed incoming transfer never touched the target account, so only the sender sees it
    @Query("""
            select t from TransferEntity t
            where t.sourceAccountId = :accountId
               or (t.targetAccountId = :accountId
                   and t.status = com.moneytransfer.transfer.domain.TransferStatus.SUCCESS)
            order by t.createdAt desc, t.id desc
            """)
    List<TransferEntity> findHistory(@Param("accountId") long accountId);
}
