package com.airline.ticketing.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /**
     * A UTC clock, injected wherever "today" is needed. Centralizing time behind a Clock
     * keeps the booking-window logic deterministic and unit-testable (tests can supply a fixed clock).
     */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    public OpenAPI airlineOpenAPI() {
        return new OpenAPI().info(new Info()
                .title("Airline Ticketing System API")
                .description("Single-airline reservation backend: schedules, search, seat inventory, booking, cancellation.")
                .version("1.0.0"));
    }
}
