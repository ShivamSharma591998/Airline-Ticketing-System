package com.airline.ticketing.integration;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves seat consistency under concurrency — the crux of the assignment.
 */
class BookingConcurrencyIntegrationTest extends AbstractIntegrationTest {

    @Test
    void concurrentBookingsForSameSeatYieldExactlyOneWinner() throws Exception {
        long scheduleId = scheduleIdFor("XY201"); // daily
        LocalDate date = nearFutureDate();
        String seat = "5D";
        int threads = 12;

        Map<String, Object> body = Map.of(
                "scheduleId", scheduleId,
                "flightDate", date.toString(),
                "passengers", List.of(Map.of("name", "Racer", "seat", seat)));

        AtomicInteger created = new AtomicInteger();
        AtomicInteger conflict = new AtomicInteger();
        AtomicInteger other = new AtomicInteger();

        runConcurrently(threads, () -> {
            ResponseEntity<JsonNode> resp = rest.postForEntity("/api/bookings", body, JsonNode.class);
            if (resp.getStatusCode() == HttpStatus.CREATED) {
                created.incrementAndGet();
            } else if (resp.getStatusCode() == HttpStatus.CONFLICT) {
                conflict.incrementAndGet();
            } else {
                other.incrementAndGet();
            }
            return null;
        });

        assertThat(created.get()).as("exactly one booking should win the seat").isEqualTo(1);
        assertThat(conflict.get()).as("all other attempts should be rejected as conflicts").isEqualTo(threads - 1);
        assertThat(other.get()).as("no unexpected statuses").isZero();

        // The seat map confirms the seat is booked exactly once.
        JsonNode seatMap = rest.getForObject(
                "/api/flights/" + scheduleId + "/seatmap?date=" + date, JsonNode.class);
        long bookedCount = 0;
        for (JsonNode s : seatMap.get("seats")) {
            if (seat.equals(s.get("seat").asText()) && "BOOKED".equals(s.get("status").asText())) {
                bookedCount++;
            }
        }
        assertThat(bookedCount).isEqualTo(1);
    }

    @Test
    void concurrentBookingsForDistinctSeatsAllSucceed() throws Exception {
        long scheduleId = scheduleIdFor("XY201");
        LocalDate date = nearFutureDate().plusDays(1);
        int threads = 10;

        AtomicInteger created = new AtomicInteger();
        List<Callable<Void>> tasks = new java.util.ArrayList<>();
        CyclicBarrier barrier = new CyclicBarrier(threads);

        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            String letters = "ABCDEFGHJK"; // Boeing 777 columns (no 'I')
            for (int i = 0; i < threads; i++) {
                String seat = "20" + letters.charAt(i % letters.length()); // 20A..20K, all distinct & valid
                Map<String, Object> body = Map.of(
                        "scheduleId", scheduleId,
                        "flightDate", date.toString(),
                        "passengers", List.of(Map.of("name", "Pax" + i, "seat", seat)));
                tasks.add(() -> {
                    barrier.await();
                    ResponseEntity<JsonNode> resp = rest.postForEntity("/api/bookings", body, JsonNode.class);
                    if (resp.getStatusCode() == HttpStatus.CREATED) {
                        created.incrementAndGet();
                    }
                    return null;
                });
            }
            for (Future<Void> f : pool.invokeAll(tasks)) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(created.get()).as("distinct seats never conflict").isEqualTo(threads);
    }

    private void runConcurrently(int threads, Callable<Void> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CyclicBarrier barrier = new CyclicBarrier(threads);
        List<Callable<Void>> tasks = new java.util.ArrayList<>();
        for (int i = 0; i < threads; i++) {
            tasks.add(() -> {
                barrier.await();     // release all threads at the same instant
                return task.call();
            });
        }
        try {
            for (Future<Void> f : pool.invokeAll(tasks)) {
                f.get();
            }
        } finally {
            pool.shutdownNow();
        }
    }
}
