package com.airline.ticketing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.transaction.annotation.EnableTransactionManagement;

/**
 * Entry point for the single-airline reservation backend.
 *
 * <p>Bootstraps the Spring context, which wires the controller -> service ->
 * repository layers and runs Flyway migrations (schema + reference seed data)
 * aga
 * inst PostgreSQL on startup.
 */
@SpringBootApplication
@EnableTransactionManagement
public class TicketingApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketingApplication.class, args);
    }
}
