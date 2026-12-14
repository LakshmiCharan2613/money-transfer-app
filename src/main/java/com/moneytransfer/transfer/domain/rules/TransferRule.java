package com.moneytransfer.transfer.domain.rules;

import com.moneytransfer.transfer.domain.TransferCandidate;

/**
 * A single business rule (Specification pattern). Each rule is its own small class, so
 * adding, removing or changing one never touches the others or the transfer flow.
 */
public interface TransferRule {

    /** Shown to the client when the rule is broken, e.g. "Single transfer limit". */
    String name();

    boolean isViolatedBy(TransferCandidate transfer);
}
