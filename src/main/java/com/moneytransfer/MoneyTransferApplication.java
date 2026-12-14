package com.moneytransfer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Three business modules - user, account, transfer - plus a small shared kernel.
 * Module boundaries are checked by ModularityTest (Spring Modulith) and the
 * hexagonal layering inside each module by HexagonalArchitectureTest (ArchUnit).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class MoneyTransferApplication {

    public static void main(String[] args) {
        SpringApplication.run(MoneyTransferApplication.class, args);
    }
}
