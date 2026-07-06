package com.airline.ticketing.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end happy path over HTTP: search -> seat map -> book -> lookup -> cancel -> re-book.
 * Uses XY201 (daily) so any in-window date operates.
 */
class BookingFlowIntegrationTest extends AbstractIntegrationTest {

    @Test
    void fullBookingLifecycle() {
        long scheduleId = scheduleIdFor("XY201");
        LocalDate date = nearFutureDate();

        // 1) Search returns the flight with full availability.
        JsonNode results = rest.getForObject(
                "/api/flights/search?source=DXB&destination=JFK&date=" + date, JsonNode.class);
        JsonNode xy201 = null;
        for (JsonNode r : results) {
            if ("XY201".equals(r.get("flightNumber").asText())) {
                xy201 = r;
            }
        }
        assertThat(xy201).isNotNull();
        int totalSeats = xy201.get("totalSeats").asInt();
        assertThat(xy201.get("availableSeats").asInt()).isEqualTo(totalSeats);

        // 2) Seat map: everything available initially.
        JsonNode seatMap = rest.getForObject(
                "/api/flights/" + scheduleId + "/seatmap?date=" + date, JsonNode.class);
        assertThat(seatMap.get("availableSeats").asInt()).isEqualTo(totalSeats);

        // 3) Book two seats.
        Map<String, Object> body = Map.of(
                "scheduleId", scheduleId,
                "flightDate", date.toString(),
                "passengers", List.of(
                        Map.of("name", "Alice", "seat", "1A"),
                        Map.of("name", "Bob", "seat", "1B")));
        ResponseEntity<JsonNode> booked = rest.postForEntity("/api/bookings", body, JsonNode.class);
        assertThat(booked.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        String pnr = booked.getBody().get("pnr").asText();
        assertThat(pnr).hasSize(6);
        assertThat(booked.getBody().get("passengerCount").asInt()).isEqualTo(2);
        assertThat(booked.getBody().get("status").asText()).isEqualTo("CONFIRMED");

        // 4) Seat map now shows two fewer available seats.
        JsonNode afterBooking = rest.getForObject(
                "/api/flights/" + scheduleId + "/seatmap?date=" + date, JsonNode.class);
        assertThat(afterBooking.get("availableSeats").asInt()).isEqualTo(totalSeats - 2);

        // 5) Lookup by PNR.
        JsonNode fetched = rest.getForObject("/api/bookings/" + pnr, JsonNode.class);
        assertThat(fetched.get("pnr").asText()).isEqualTo(pnr);

        // 6) Cancel -> seats released.
        ResponseEntity<JsonNode> cancelled =
                rest.postForEntity("/api/bookings/" + pnr + "/cancel", null, JsonNode.class);
        assertThat(cancelled.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(cancelled.getBody().get("status").asText()).isEqualTo("CANCELLED");

        // 7) Availability restored; the freed seats can be re-booked.
        JsonNode afterCancel = rest.getForObject(
                "/api/flights/" + scheduleId + "/seatmap?date=" + date, JsonNode.class);
        assertThat(afterCancel.get("availableSeats").asInt()).isEqualTo(totalSeats);

        ResponseEntity<JsonNode> rebook = rest.postForEntity("/api/bookings",
                Map.of("scheduleId", scheduleId, "flightDate", date.toString(),
                        "passengers", List.of(Map.of("name", "Carol", "seat", "1A"))),
                JsonNode.class);
        assertThat(rebook.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void bookingAnAlreadyHeldSeatReturns409() {
        long scheduleId = scheduleIdFor("XY410");
        LocalDate date = nearFutureDate();

        Map<String, Object> first = Map.of("scheduleId", scheduleId, "flightDate", date.toString(),
                "passengers", List.of(Map.of("name", "First", "seat", "10C")));
        assertThat(rest.postForEntity("/api/bookings", first, JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);

        Map<String, Object> clash = Map.of("scheduleId", scheduleId, "flightDate", date.toString(),
                "passengers", List.of(Map.of("name", "Second", "seat", "10C")));
        ResponseEntity<JsonNode> conflict = rest.postForEntity("/api/bookings", clash, JsonNode.class);
        assertThat(conflict.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void searchOutsideOperatingDayReturnsNothingForThatFlight() {
        // XY700 operates only Wed & Sat. Pick a Monday.
        LocalDate monday = nextDate(java.time.DayOfWeek.MONDAY);
        JsonNode results = rest.getForObject(
                "/api/flights/search?source=DXB&destination=SYD&date=" + monday, JsonNode.class);
        for (JsonNode r : results) {
            assertThat(r.get("flightNumber").asText()).isNotEqualTo("XY700");
        }
    }
}
