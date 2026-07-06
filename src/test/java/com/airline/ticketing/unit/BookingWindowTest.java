package com.airline.ticketing.unit;

import com.airline.ticketing.exception.ValidationException;
import com.airline.ticketing.service.BookingWindow;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

class BookingWindowTest {

    // Fixed "today" = 2026-01-01 UTC.
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC);
    private final BookingWindow window = new BookingWindow(fixedClock);

    @Test
    void todayIsWithinWindow() {
        assertThat(window.isWithinWindow(LocalDate.of(2026, 1, 1))).isTrue();
    }

    @Test
    void lastBookableDayIsWithinWindow() {
        assertThat(window.isWithinWindow(LocalDate.of(2026, 1, 1).plusDays(365))).isTrue();
    }

    @Test
    void yesterdayIsRejected() {
        assertThat(window.isWithinWindow(LocalDate.of(2025, 12, 31))).isFalse();
        assertThatThrownBy(() -> window.validateWithinWindow(LocalDate.of(2025, 12, 31)))
                .isInstanceOf(ValidationException.class);
    }

    @Test
    void beyondOneYearIsRejected() {
        assertThat(window.isWithinWindow(LocalDate.of(2026, 1, 1).plusDays(366))).isFalse();
    }

    @Test
    void midWindowDateIsAccepted() {
        assertThatCode(() -> window.validateWithinWindow(LocalDate.of(2026, 6, 15)))
                .doesNotThrowAnyException();
    }
}
