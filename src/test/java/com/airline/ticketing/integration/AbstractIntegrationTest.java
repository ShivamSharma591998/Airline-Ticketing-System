package com.airline.ticketing.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.TemporalAdjusters;

/**
 * Base for HTTP-level integration tests. Spins up a real PostgreSQL via Testcontainers
 * (requires a running Docker daemon) so that pessimistic row locking and the partial
 * unique index behave exactly as in production. Flyway applies the schema + seed data.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
abstract class AbstractIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    protected TestRestTemplate rest;

    /** The next occurrence of the given weekday, at least a few days out and within the window. */
    protected LocalDate nextDate(DayOfWeek dayOfWeek) {
        return LocalDate.now(ZoneOffset.UTC).plusDays(2).with(TemporalAdjusters.nextOrSame(dayOfWeek));
    }

    /** A safely in-window date for a daily flight. */
    protected LocalDate nearFutureDate() {
        return LocalDate.now(ZoneOffset.UTC).plusDays(7);
    }

    /** Resolve a seeded schedule's id by flight number via the admin listing endpoint. */
    protected long scheduleIdFor(String flightNumber) {
        JsonNode schedules = rest.getForObject("/api/admin/schedules", JsonNode.class);
        for (JsonNode s : schedules) {
            if (flightNumber.equals(s.get("flightNumber").asText())) {
                return s.get("scheduleId").asLong();
            }
        }
        throw new IllegalStateException("Seeded schedule not found: " + flightNumber);
    }
}
