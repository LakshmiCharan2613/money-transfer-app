package com.moneytransfer.transfer.application.port;

import com.moneytransfer.transfer.domain.Transfer;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Outbound port: how transfers are stored. */
public interface TransferRepository {

    Transfer save(Transfer transfer);

    Optional<Transfer> findById(long id);

    /** Newest first. Outgoing transfers in any status, incoming only when successful. */
    List<Transfer> findHistory(long accountId);

    /** Sum of successful outgoing transfers since the given instant, in the account's currency. */
    BigDecimal sumSuccessfulOutgoingSince(long accountId, Instant since);
}
