package com.airline.ticketing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

/**
 * Back-office request to create a flight schedule (template).
 * Times are UTC times-of-day (HH:mm). {@code arrivalDayOffset} = calendar days the
 * arrival lands after departure (0 = same day, 1 = next-day arrival).
 */
public record CreateScheduleRequest(

        @NotBlank(message = "flightNumber is required")
        String flightNumber,

        @NotBlank(message = "sourceAirportCode is required")
        String sourceAirportCode,

        @NotBlank(message = "destinationAirportCode is required")
        String destinationAirportCode,

        @NotNull(message = "departureTime is required (HH:mm)")
        @JsonFormat(pattern = "HH:mm")
        LocalTime departureTime,

        @NotNull(message = "arrivalTime is required (HH:mm)")
        @JsonFormat(pattern = "HH:mm")
        LocalTime arrivalTime,

        Integer arrivalDayOffset,

        @NotNull(message = "aircraftId is required")
        Long aircraftId,

        @NotEmpty(message = "daysOfOperation must contain at least one day")
        Set<DayOfWeek> daysOfOperation
) {
    public int arrivalDayOffsetOrZero() {
        return arrivalDayOffset == null ? 0 : arrivalDayOffset;
    }
}
