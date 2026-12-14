package com.moneytransfer.transfer.adapter.exchangerate;

import com.moneytransfer.transfer.application.port.ExchangeRatePort;
import com.moneytransfer.transfer.application.port.ExchangeRateUnavailableException;
import com.moneytransfer.transfer.domain.ExchangeRate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;
import java.util.Currency;

/** Driven adapter behind {@link ExchangeRatePort}: translates Frankfurter's answers and failures. */
@Component
class FrankfurterExchangeRateAdapter implements ExchangeRatePort {

    private static final Logger log = LoggerFactory.getLogger(FrankfurterExchangeRateAdapter.class);

    private final FrankfurterClient client;

    FrankfurterExchangeRateAdapter(FrankfurterClient client) {
        this.client = client;
    }

    @Override
    public ExchangeRate currentRate(Currency from, Currency to) {
        FrankfurterClient.LatestRates response;
        try {
            response = client.latest(from.getCurrencyCode(), to.getCurrencyCode());
        } catch (HttpClientErrorException.NotFound e) {
            // Frankfurter answers 404 for a currency it does not publish
            throw noRate(from, to, e);
        } catch (RestClientException e) {
            // 5xx, 429, timeouts, connection refused, unreadable body ...
            log.warn("Exchange rate call failed for {}->{}: {}", from, to, e.getMessage());
            throw new ExchangeRateUnavailableException(
                    "Exchange rate service is currently unavailable, please try again later", e);
        }

        BigDecimal rate = response == null || response.rates() == null ? null : response.rates().get(to.getCurrencyCode());
        if (rate == null || rate.signum() <= 0) {
            throw noRate(from, to, null);
        }
        return new ExchangeRate(from, to, rate);
    }

    private static ExchangeRateUnavailableException noRate(Currency from, Currency to, Exception cause) {
        return new ExchangeRateUnavailableException(
                "No exchange rate available for " + from.getCurrencyCode() + " to " + to.getCurrencyCode(), cause);
    }
}
