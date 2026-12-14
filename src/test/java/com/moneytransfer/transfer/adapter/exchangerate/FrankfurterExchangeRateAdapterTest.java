package com.moneytransfer.transfer.adapter.exchangerate;

import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import com.moneytransfer.transfer.application.port.ExchangeRateUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.Currency;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.notFound;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.serverError;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** The adapter against a real HTTP server (WireMock) speaking Frankfurter's protocol. */
class FrankfurterExchangeRateAdapterTest {

    @RegisterExtension
    static WireMockExtension frankfurter = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    private static final Currency EUR = Currency.getInstance("EUR");
    private static final Currency USD = Currency.getInstance("USD");

    private FrankfurterExchangeRateAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = adapterFor(frankfurter.baseUrl());
    }

    private static FrankfurterExchangeRateAdapter adapterFor(String baseUrl) {
        var properties = new ExchangeRateProperties(baseUrl, Duration.ofMillis(500), Duration.ofMillis(500));
        return new FrankfurterExchangeRateAdapter(FrankfurterClientConfig.create(RestClient.builder(), properties));
    }

    @Test
    void readsTheRate() {
        frankfurter.stubFor(get(urlPathEqualTo("/latest"))
                .withQueryParam("base", equalTo("EUR"))
                .withQueryParam("symbols", equalTo("USD"))
                .willReturn(okJson("""
                        {"amount":1.0,"base":"EUR","date":"2026-12-11","rates":{"USD":1.082}}""")));

        assertThat(adapter.currentRate(EUR, USD).rate()).isEqualByComparingTo("1.082");
        frankfurter.verify(1, getRequestedFor(urlPathEqualTo("/latest")));
    }

    @Test
    void unknownCurrency() {
        frankfurter.stubFor(get(urlPathEqualTo("/latest")).willReturn(notFound().withBody("{\"message\":\"not found\"}")));

        assertThatThrownBy(() -> adapter.currentRate(EUR, USD))
                .isInstanceOf(ExchangeRateUnavailableException.class)
                .hasMessage("No exchange rate available for EUR to USD");
    }

    @Test
    void rateMissingFromTheAnswer() {
        frankfurter.stubFor(get(urlPathEqualTo("/latest")).willReturn(okJson("""
                {"amount":1.0,"base":"EUR","date":"2026-12-11","rates":{}}""")));

        assertThatThrownBy(() -> adapter.currentRate(EUR, USD))
                .hasMessage("No exchange rate available for EUR to USD");
    }

    @Test
    void serviceAnswers500() {
        frankfurter.stubFor(get(urlPathEqualTo("/latest")).willReturn(serverError()));

        assertThatThrownBy(() -> adapter.currentRate(EUR, USD))
                .isInstanceOf(ExchangeRateUnavailableException.class)
                .hasMessageContaining("currently unavailable");
    }

    @Test
    void slowAnswerHitsTheReadTimeout() {
        frankfurter.stubFor(get(urlPathEqualTo("/latest")).willReturn(okJson("""
                {"amount":1.0,"base":"EUR","date":"2026-12-11","rates":{"USD":1.08}}""").withFixedDelay(2000)));

        assertThatThrownBy(() -> adapter.currentRate(EUR, USD))
                .isInstanceOf(ExchangeRateUnavailableException.class)
                .hasMessageContaining("currently unavailable");
    }

    @Test
    void garbageBody() {
        frankfurter.stubFor(get(urlPathEqualTo("/latest"))
                .willReturn(aResponse().withHeader("Content-Type", "application/json").withBody("<html>")));

        assertThatThrownBy(() -> adapter.currentRate(EUR, USD))
                .isInstanceOf(ExchangeRateUnavailableException.class);
    }

    @Test
    void serviceNotReachable() {
        var unreachable = adapterFor("http://localhost:1");

        assertThatThrownBy(() -> unreachable.currentRate(EUR, USD))
                .isInstanceOf(ExchangeRateUnavailableException.class);
    }
}
