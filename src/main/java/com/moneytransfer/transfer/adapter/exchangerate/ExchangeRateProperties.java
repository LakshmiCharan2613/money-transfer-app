package com.moneytransfer.transfer.adapter.exchangerate;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "exchange-rate")
record ExchangeRateProperties(String baseUrl, Duration connectTimeout, Duration readTimeout) {
}
