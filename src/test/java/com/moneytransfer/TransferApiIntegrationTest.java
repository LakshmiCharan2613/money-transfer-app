package com.moneytransfer;

import com.moneytransfer.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.Map;

import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TransferApiIntegrationTest extends IntegrationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void sameCurrency_annaSendsBen200() throws Exception {
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "EUR", "0");

        transfer(anna, ben, "200")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUCCESS"))
                .andExpect(jsonPath("$.amountSent").value(200.00))
                .andExpect(jsonPath("$.sentCurrency").value("EUR"))
                .andExpect(jsonPath("$.amountReceived").value(200.00))
                .andExpect(jsonPath("$.exchangeRate").doesNotExist());

        assertBalance(anna, "800.00");
        assertBalance(ben, "200.00");
        FRANKFURTER.verify(0, getRequestedFor(urlPathEqualTo("/latest")));
    }

    @Test
    void crossCurrency_convertedWithTheLiveRateWhichIsStored() throws Exception {
        stubRate("EUR", "USD", "1.10");
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "USD", "0");

        long transferId = id(transfer(anna, ben, "100")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountSent").value(100.00))
                .andExpect(jsonPath("$.sentCurrency").value("EUR"))
                .andExpect(jsonPath("$.amountReceived").value(110.00))
                .andExpect(jsonPath("$.receivedCurrency").value("USD"))
                .andExpect(jsonPath("$.exchangeRate").value(1.10)), "transferId");

        assertBalance(anna, "900.00");
        assertBalance(ben, "110.00");

        // straight from the table: the rate used stays with the transfer
        Map<String, Object> row = jdbc.queryForMap("select * from transfers where id = ?", transferId);
        assertThat((BigDecimal) row.get("exchange_rate")).isEqualByComparingTo("1.10");
        assertThat((BigDecimal) row.get("received_amount")).isEqualByComparingTo("110");
    }

    @Test
    void ruleViolations_422ListsAllRules_andIsStoredAsFailed() throws Exception {
        stubRate("EUR", "USD", "1.10");
        long anna = openAccount(createUser("Anna"), "EUR", "5000");
        long ben = openAccount(createUser("Ben"), "USD", "0");

        transfer(anna, ben, "1200")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.trace-id", notNullValue()))
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value("Rules violated: Single transfer limit, Cross-currency limit"));

        assertBalance(anna, "5000.00");
        assertBalance(ben, "0.00");
        mockMvc.perform(get("/api/accounts/" + anna + "/transfers"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("FAILED"))
                .andExpect(jsonPath("$[0].direction").value("OUTGOING"))
                .andExpect(jsonPath("$[0].amountSent").value(1200.00))
                .andExpect(jsonPath("$[0].failureReason").value(
                        "Rules violated: Single transfer limit, Cross-currency limit"));
        mockMvc.perform(get("/api/accounts/" + ben + "/transfers")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void dailyLimit_countsOnlyTodaysSuccessfulTransfers() throws Exception {
        long anna = openAccount(createUser("Anna"), "EUR", "10000");
        long ben = openAccount(createUser("Ben"), "EUR", "0");

        transfer(anna, ben, "1000").andExpect(status().isCreated());
        transfer(anna, ben, "1500").andExpect(status().isUnprocessableEntity()); // failed - does not count
        transfer(anna, ben, "1000").andExpect(status().isCreated());
        transfer(anna, ben, "500").andExpect(status().isCreated());              // exactly 2,500

        transfer(anna, ben, "0.01")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value("Rules violated: Daily limit"));

        assertBalance(anna, "7500.00");
        assertBalance(ben, "2500.00");
    }

    @Test
    void dailyLimitIsPerSourceAccount() throws Exception {
        long user = createUser("Anna");
        long first = openAccount(user, "EUR", "5000");
        long second = openAccount(user, "EUR", "5000");
        long ben = openAccount(createUser("Ben"), "EUR", "0");

        transfer(first, ben, "1000").andExpect(status().isCreated());
        transfer(first, ben, "1000").andExpect(status().isCreated());
        transfer(first, ben, "1000").andExpect(status().isUnprocessableEntity());
        transfer(second, ben, "1000").andExpect(status().isCreated());
    }

    @Test
    void insufficientBalance_422() throws Exception {
        long anna = openAccount(createUser("Anna"), "EUR", "100");
        long ben = openAccount(createUser("Ben"), "EUR", "0");

        transfer(anna, ben, "100.01")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(
                        "Insufficient balance: account " + anna + " has 100.00 EUR, tried to send 100.01 EUR"));
        assertBalance(anna, "100.00");
    }

    @Test
    void rateServiceDown_503_andIsStoredAsFailed() throws Exception {
        stubRateServiceDown();
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "USD", "0");

        transfer(anna, ben, "100")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(
                        "Exchange rate service is currently unavailable, please try again later"));

        assertBalance(anna, "1000.00");
        mockMvc.perform(get("/api/accounts/" + anna + "/transfers"))
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].status").value("FAILED"));
    }

    @Test
    void currencyWithoutPublishedRate_503WithClearMessage() throws Exception {
        // nothing stubbed for EUR->JPY: WireMock answers 404, like Frankfurter does
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "JPY", "0");

        transfer(anna, ben, "10")
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value("No exchange rate available for EUR to JPY"));
    }

    @Test
    void invalidRequests_400_andNotStored() throws Exception {
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "EUR", "0");

        transfer(anna, anna, "10")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Source and target account must be different"));
        transfer(anna, ben, "0")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed: amount must be greater than 0"));
        transfer(anna, ben, "-5").andExpect(status().isBadRequest());
        transfer(anna, ben, "1.001").andExpect(status().isBadRequest());
        postJson("/api/transfers", "{ not json").andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/accounts/" + anna + "/transfers")).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void unknownTargetAccount_404() throws Exception {
        long anna = openAccount(createUser("Anna"), "EUR", "1000");

        transfer(anna, 999999, "10")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Account 999999 not found"));
    }

    @Test
    void historyShowsBothDirectionsNewestFirst() throws Exception {
        stubRate("EUR", "USD", "1.10");
        stubRate("USD", "EUR", "0.90");
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "USD", "500");

        transfer(anna, ben, "100").andExpect(status().isCreated());
        transfer(ben, anna, "50").andExpect(status().isCreated());

        mockMvc.perform(get("/api/accounts/" + anna + "/transfers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].direction").value("INCOMING"))
                .andExpect(jsonPath("$[0].counterpartyAccountId").value(ben))
                .andExpect(jsonPath("$[0].amountSent").value(50.00))
                .andExpect(jsonPath("$[0].sentCurrency").value("USD"))
                .andExpect(jsonPath("$[0].amountReceived").value(45.00))
                .andExpect(jsonPath("$[0].exchangeRate").value(0.90))
                .andExpect(jsonPath("$[1].direction").value("OUTGOING"))
                .andExpect(jsonPath("$[1].amountReceived").value(110.00));
    }

    @Test
    void getSingleTransfer() throws Exception {
        long anna = openAccount(createUser("Anna"), "EUR", "1000");
        long ben = openAccount(createUser("Ben"), "EUR", "0");
        long id = id(transfer(anna, ben, "10"), "transferId");

        mockMvc.perform(get("/api/transfers/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.transferId").value(id))
                .andExpect(jsonPath("$.amountReceived").value(10.00));
    }

    private void assertBalance(long accountId, String expected) throws Exception {
        mockMvc.perform(get("/api/accounts/" + accountId))
                .andExpect(jsonPath("$.balance").value(new BigDecimal(expected).doubleValue()));
    }
}
