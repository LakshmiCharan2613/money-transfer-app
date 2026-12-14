package com.moneytransfer.transfer.domain.rules;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.List;

import static com.moneytransfer.transfer.domain.TransferFixtures.candidate;
import static org.assertj.core.api.Assertions.assertThat;

class TransferRulesTest {

    private final TransferRule single = new SingleTransferLimitRule(new BigDecimal("1000"));
    private final TransferRule daily = new DailyLimitRule(new BigDecimal("2500"));
    private final TransferRule crossCurrency = new CrossCurrencyLimitRule(new BigDecimal("500"));

    @ParameterizedTest(name = "single: {0} -> violated {1}")
    @CsvSource({"999.99, false", "1000, false", "1000.01, true"})
    void singleTransferLimit(String amount, boolean violated) {
        assertThat(single.isViolatedBy(candidate(amount, "EUR"))).isEqualTo(violated);
    }

    @ParameterizedTest(name = "daily: sent {0} + {1} -> violated {2}")
    @CsvSource({"0, 1000, false", "1500, 1000, false", "1500, 1000.01, true", "2500, 0.01, true"})
    void dailyLimitIncludesTheCurrentTransfer(String sentToday, String amount, boolean violated) {
        assertThat(daily.isViolatedBy(candidate(amount, "EUR", "5000", sentToday))).isEqualTo(violated);
    }

    @ParameterizedTest(name = "cross-currency: {0} EUR->{1} -> violated {2}")
    @CsvSource({"900, EUR, false", "500, USD, false", "500.01, USD, true"})
    void crossCurrencyLimit(String amount, String target, boolean violated) {
        assertThat(crossCurrency.isViolatedBy(candidate(amount, target))).isEqualTo(violated);
    }

    @Nested
    class Engine {

        private final TransferRules rules = new TransferRules(List.of(single, daily, crossCurrency));

        @Test
        void reportsEveryBrokenRule_exampleFromTheAssignment() {
            assertThat(rules.violatedBy(candidate("1200", "USD")))
                    .containsExactly("Single transfer limit", "Cross-currency limit");
        }

        @Test
        void allThree() {
            assertThat(rules.violatedBy(candidate("1200", "USD", "5000", "2000")))
                    .containsExactly("Single transfer limit", "Daily limit", "Cross-currency limit");
        }

        @Test
        void none() {
            assertThat(rules.violatedBy(candidate("200", "EUR"))).isEmpty();
        }

        @Test
        void aNewRuleIsJustAnotherImplementation() {
            TransferRule noRoundAmounts = new TransferRule() {
                public String name() {
                    return "No round amounts";
                }

                public boolean isViolatedBy(com.moneytransfer.transfer.domain.TransferCandidate t) {
                    return t.amount().amount().remainder(new BigDecimal("100")).signum() == 0;
                }
            };
            TransferRules extended = new TransferRules(List.of(single, noRoundAmounts));

            assertThat(extended.violatedBy(candidate("200", "EUR"))).containsExactly("No round amounts");
        }
    }
}
