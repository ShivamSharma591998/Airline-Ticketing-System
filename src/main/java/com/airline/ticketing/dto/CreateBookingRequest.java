package com.airline.ticketing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.List;

/**
 * Request to book one or more seats on a specific flight instance, identified by
 * (scheduleId, flightDate). Each passenger is paired with the seat they occupy.
 */
public record CreateBookingRequest(

        @NotNull(message = "scheduleId is required")
        Long scheduleId,

        @NotNull(message = "flightDate is required (yyyy-MM-dd)")
        @JsonFormat(pattern = "yyyy-MM-dd")
        LocalDate flightDate,

        @NotEmpty(message = "at least one passenger is required")
        @Valid
        List<PassengerSeat> passengers
) {
    /** A passenger and their chosen seat. */
    public record PassengerSeat(
            @NotBlank(message = "passenger name is required")
            String name,

            @NotBlank(message = "seat is required")
            String seat
    ) {
    }
}
