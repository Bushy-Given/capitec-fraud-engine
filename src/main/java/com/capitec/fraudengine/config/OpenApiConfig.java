package com.capitec.fraudengine.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Capitec Fraud Rule Engine API")
                        .description("""
                                A production-grade fraud detection service that ingests categorised transaction events,
                                evaluates them against a configurable rule set, and exposes a REST API for
                                submitting transactions, managing fraud alerts, and retrieving statistics.

                                **Fraud Rules in use:**
                                - `VELOCITY_CHECK` — more than 5 transactions in 10 minutes (same customer)
                                - `LARGE_AMOUNT` — single transaction exceeds R50,000
                                - `UNUSUAL_HOURS` — transaction between 23:00–05:00
                                - `DUPLICATE_TRANSACTION` — same amount and merchant within 5 minutes
                                - `HIGH_RISK_MERCHANT` — merchant in gambling, crypto, forex, etc.
                                - `RAPID_LOCATION_CHANGE` — different country within 1 hour (impossible travel)

                                A transaction is **flagged** when the total risk score ≥ 40.
                                """)
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Capitec Bank — FRUAD RULE")
                                .email("fraud@capitecbank.co.za"))
                        .license(new License()
                                .name("Internal Use Only")))
                .servers(List.of(
                        new Server().url("http://localhost:8081").description("Docker Compose"),
                        new Server().url("http://localhost:8080").description("Local / IDE")
                ));
    }
}
