package com.airline.ticketing.unit;

import com.airline.ticketing.domain.Aircraft;
import com.airline.ticketing.domain.Airport;
import com.airline.ticketing.domain.FlightSchedule;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;

import static org.assertj.core.api.Assertions.assertThat;

class FlightScheduleTest {

    private FlightSchedule scheduleOn(EnumSet<DayOfWeek> days) {
        Airport dxb = new Airport("DXB", "Dubai", "Dubai", "UAE");
        Airport lhr = new Airport("LHR", "Heathrow", "London", "UK");
        Aircraft a320 = new Aircraft("Airbus A320-200", 30, "ABCDEF");
        return new FlightSchedule("XY101", dxb, lhr,
                LocalTime.of(9, 30), LocalTime.of(13, 45), 0, a320, days);
    }

    @Test
    void operatesOnListedWeekday() {
        FlightSchedule schedule = scheduleOn(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY));

        // 2026-07-06 is a Monday.
        assertThat(schedule.operatesOn(LocalDate.of(2026, 7, 6))).isTrue();
        // 2026-07-08 is a Wednesday.
        assertThat(schedule.operatesOn(LocalDate.of(2026, 7, 8))).isTrue();
    }

    @Test
    void doesNotOperateOnUnlistedWeekday() {
        FlightSchedule schedule = scheduleOn(EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY));

        // 2026-07-07 is a Tuesday.
        assertThat(schedule.operatesOn(LocalDate.of(2026, 7, 7))).isFalse();
    }
}
