package com.moneytransfer.transfer.adapter.exchangerate;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import java.net.http.HttpClient;

@Configuration
class FrankfurterClientConfig {

    /**
     * Short timeouts on purpose: a customer request is waiting on this call, so a slow
     * rate service should become a quick, clear 503 instead of a hanging request.
     */
    @Bean
    FrankfurterClient frankfurterClient(RestClient.Builder builder, ExchangeRateProperties properties) {
        return create(builder, properties);
    }

    static FrankfurterClient create(RestClient.Builder builder, ExchangeRateProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.connectTimeout()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.readTimeout());

        RestClient restClient = builder
                .baseUrl(properties.baseUrl())
                .requestFactory(requestFactory)
                .build();
        return HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient))
                .build()
                .createClient(FrankfurterClient.class);
    }
}
