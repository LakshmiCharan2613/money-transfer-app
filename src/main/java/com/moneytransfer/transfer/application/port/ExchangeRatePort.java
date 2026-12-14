package com.moneytransfer.transfer.application.port;

import com.moneytransfer.transfer.domain.ExchangeRate;

import java.util.Currency;

/** Outbound port: where current exchange rates come from. Implemented by the Frankfurter adapter. */
public interface ExchangeRatePort {

    /** @throws ExchangeRateUnavailableException when no rate can be obtained */
    ExchangeRate currentRate(Currency from, Currency to);
}
