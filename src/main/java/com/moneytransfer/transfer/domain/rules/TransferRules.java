package com.moneytransfer.transfer.domain.rules;

import com.moneytransfer.transfer.domain.TransferCandidate;

import java.util.List;

/**
 * The rule engine: evaluates every rule and returns the names of all broken ones,
 * in a stable order, so the client learns everything that is wrong in one response.
 */
public final class TransferRules {

    private final List<TransferRule> rules;

    public TransferRules(List<TransferRule> rules) {
        this.rules = List.copyOf(rules);
    }

    public List<String> violatedBy(TransferCandidate transfer) {
        return rules.stream()
                .filter(rule -> rule.isViolatedBy(transfer))
                .map(TransferRule::name)
                .toList();
    }
}
