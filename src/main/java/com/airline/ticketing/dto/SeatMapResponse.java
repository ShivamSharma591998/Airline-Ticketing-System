package com.airline.ticketing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.util.List;

/** Real-time seat map for a flight instance. */
public record SeatMapResponse(
        Long scheduleId,
        String flightNumber,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate flightDate,
        String aircraftType,
        int totalSeats,
        int availableSeats,
        List<SeatView> seats
) {
    /** One seat and whether it is currently AVAILABLE or BOOKED. */
    public record SeatView(String seat, String status) {
    }
}
