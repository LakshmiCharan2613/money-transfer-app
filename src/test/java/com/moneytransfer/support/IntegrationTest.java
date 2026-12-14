package com.moneytransfer.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The whole application - web, services, JPA, Flyway, H2 - with nothing mocked inside it.
 * The only stand-in is at the system boundary: WireMock plays the Frankfurter API over real HTTP,
 * so the declarative client, its error handling and the JSON mapping are all exercised.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class IntegrationTest {

    // one server for the whole test run, so the cached Spring context keeps a valid base URL
    protected static final WireMockServer FRANKFURTER = new WireMockServer(wireMockConfig().dynamicPort());

    static {
        FRANKFURTER.start();
        Runtime.getRuntime().addShutdownHook(new Thread(FRANKFURTER::stop));
    }

    @DynamicPropertySource
    static void exchangeRateApi(DynamicPropertyRegistry registry) {
        registry.add("exchange-rate.base-url", FRANKFURTER::baseUrl);
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @BeforeEach
    void resetExchangeRateApi() {
        FRANKFURTER.resetAll();
    }

    protected static void stubRate(String from, String to, String rate) {
        FRANKFURTER.stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo(from))
                .withQueryParam("symbols", equalTo(to))
                .willReturn(okJson("""
                        {"amount":1.0,"base":"%s","date":"2026-12-11","rates":{"%s":%s}}"""
                        .formatted(from, to, rate))));
    }

    protected static void stubRateServiceDown() {
        FRANKFURTER.stubFor(get(urlPathEqualTo("/latest")).willReturn(serverError()));
    }

    protected long createUser(String name) throws Exception {
        String email = name.toLowerCase() + "-" + UUID.randomUUID() + "@example.com";
        return id(postJson("/api/users", """
                {"name":"%s","email":"%s"}""".formatted(name, email)).andExpect(status().isCreated()), "id");
    }

    protected long openAccount(long userId, String currency, String openingBalance) throws Exception {
        return id(postJson("/api/users/" + userId + "/accounts", """
                {"currency":"%s","openingBalance":%s}""".formatted(currency, openingBalance))
                .andExpect(status().isCreated()), "id");
    }

    protected ResultActions transfer(long from, long to, String amount) throws Exception {
        return postJson("/api/transfers", """
                {"sourceAccountId":%d,"targetAccountId":%d,"amount":%s}""".formatted(from, to, amount));
    }

    protected ResultActions postJson(String url, String body) throws Exception {
        return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected long id(ResultActions result, String field) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString()).get(field).asLong();
    }
}
