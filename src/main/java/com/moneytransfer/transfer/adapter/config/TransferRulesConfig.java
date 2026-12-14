package com.moneytransfer.transfer.adapter.config;

import com.moneytransfer.transfer.domain.rules.CrossCurrencyLimitRule;
import com.moneytransfer.transfer.domain.rules.DailyLimitRule;
import com.moneytransfer.transfer.domain.rules.SingleTransferLimitRule;
import com.moneytransfer.transfer.domain.rules.TransferRules;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * The domain rules are plain Java, so Spring wiring happens here. The list order is the order
 * violations are reported in. A new rule = one new class + one line in this list.
 */
@Configuration
class TransferRulesConfig {

    @Bean
    TransferRules transferRules(TransferLimitsProperties limits) {
        return new TransferRules(List.of(
                new SingleTransferLimitRule(limits.singleTransfer()),
                new DailyLimitRule(limits.daily()),
                new CrossCurrencyLimitRule(limits.crossCurrency())));
    }
}
