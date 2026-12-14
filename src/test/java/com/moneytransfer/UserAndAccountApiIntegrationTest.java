package com.moneytransfer;

import com.moneytransfer.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class UserAndAccountApiIntegrationTest extends IntegrationTest {

    @Test
    void createUser_normalisesEmail() throws Exception {
        postJson("/api/users", """
                {"name":"Anna","email":"Anna.Smith@Example.com"}""")
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.name").value("Anna"))
                .andExpect(jsonPath("$.email").value("anna.smith@example.com"));
    }

    @Test
    void duplicateEmail_409FromTheDatabaseConstraint() throws Exception {
        String body = """
                {"name":"Ben","email":"ben.duplicate@example.com"}""";
        postJson("/api/users", body).andExpect(status().isCreated());

        postJson("/api/users", body.replace("ben.duplicate", "BEN.duplicate"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("A user with email ben.duplicate@example.com already exists"));
    }

    @Test
    void invalidUser_400InTheErrorModel() throws Exception {
        postJson("/api/users", """
                {"name":"","email":"not-an-email"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.trace-id").value(matchesPattern("[0-9a-f-]{36}")))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Validation failed: email must be a well-formed email address; name must not be blank"));
    }

    @Test
    void openAccountsAndViewBalance() throws Exception {
        long user = createUser("Anna");
        long eur = openAccount(user, "EUR", "1000");
        openAccount(user, "usd", "null");

        mockMvc.perform(get("/api/accounts/" + eur))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(user))
                .andExpect(jsonPath("$.currency").value("EUR"))
                .andExpect(jsonPath("$.balance").value(1000.00));

        mockMvc.perform(get("/api/users/" + user + "/accounts"))
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[1].currency").value("USD"))
                .andExpect(jsonPath("$[1].balance").value(0));
    }

    @Test
    void unknownCurrency_400() throws Exception {
        long user = createUser("Anna");
        postJson("/api/users/" + user + "/accounts", """
                {"currency":"XYZ"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Unknown currency code XYZ"));
    }

    @Test
    void negativeOpeningBalance_400() throws Exception {
        long user = createUser("Anna");
        postJson("/api/users/" + user + "/accounts", """
                {"currency":"EUR","openingBalance":-5}""")
                .andExpect(status().isBadRequest());
    }

    @Test
    void accountForUnknownUser_404() throws Exception {
        postJson("/api/users/999999/accounts", """
                {"currency":"EUR"}""")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User 999999 not found"));
    }

    @Test
    void unknownAccount_404() throws Exception {
        mockMvc.perform(get("/api/accounts/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Account 999999 not found"));
    }

    @Test
    void callerTraceIdIsReused() throws Exception {
        mockMvc.perform(get("/api/accounts/999999").header("X-Trace-Id", "my-trace-123456"))
                .andExpect(header().string("X-Trace-Id", "my-trace-123456"))
                .andExpect(jsonPath("$.trace-id").value("my-trace-123456"));
    }
}
