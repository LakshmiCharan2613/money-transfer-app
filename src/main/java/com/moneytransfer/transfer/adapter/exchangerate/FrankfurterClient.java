package com.moneytransfer.transfer.adapter.exchangerate;

import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/**
 * Declarative HTTP client (Spring 6 HTTP interface) for https://frankfurter.dev.
 * Spring generates the implementation on top of RestClient - no hand-written request code.
 *
 * GET /latest?base=EUR&symbols=USD -> {"amount":1.0,"base":"EUR","date":"2026-12-11","rates":{"USD":1.082}}
 */
@HttpExchange
interface FrankfurterClient {

    @GetExchange("/latest")
    LatestRates latest(@RequestParam("base") String base, @RequestParam("symbols") String symbols);

    record LatestRates(BigDecimal amount, String base, LocalDate date, Map<String, BigDecimal> rates) {
    }
}
