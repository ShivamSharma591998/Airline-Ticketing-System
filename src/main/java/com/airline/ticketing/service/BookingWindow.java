package com.airline.ticketing.service;

import com.airline.ticketing.exception.ValidationException;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Encapsulates the booking-window rule: a flight date must be between today and one year
 * (365 days) ahead, inclusive. Uses the injected UTC {@link Clock} so "today" is deterministic.
 */
@Component
public class BookingWindow {

    static final int WINDOW_DAYS = 365;

    private final Clock clock;

    public BookingWindow(Clock clock) {
        this.clock = clock;
    }

    public LocalDate today() {
        return LocalDate.now(clock);
    }

    public LocalDate lastBookableDate() {
        return today().plusDays(WINDOW_DAYS);
    }

    public boolean isWithinWindow(LocalDate date) {
        LocalDate today = today();
        return !date.isBefore(today) && !date.isAfter(today.plusDays(WINDOW_DAYS));
    }

    /** Validates the date is in range, throwing {@link ValidationException} (HTTP 400) otherwise. */
    public void validateWithinWindow(LocalDate date) {
        if (!isWithinWindow(date)) {
            throw new ValidationException(
                    "flightDate must be between %s and %s (inclusive); got %s"
                            .formatted(today(), lastBookableDate(), date));
        }
    }
}
