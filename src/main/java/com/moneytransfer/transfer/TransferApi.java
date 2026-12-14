package com.moneytransfer.transfer;

import com.moneytransfer.transfer.domain.Transfer;

import java.math.BigDecimal;
import java.util.List;

/** The transfer module's inbound port. */
public interface TransferApi {

    /**
     * @throws com.moneytransfer.transfer.domain.TransferRejectedException when a rule or the balance says no
     *         (the attempt is still stored as FAILED)
     */
    Transfer transfer(TransferCommand command);

    Transfer get(long transferId);

    /** Everything the account sent (including failed attempts) and everything it successfully received. */
    List<Transfer> history(long accountId);

    /** @param amount in the currency of the source account */
    record TransferCommand(long sourceAccountId, long targetAccountId, BigDecimal amount) {
    }
}
