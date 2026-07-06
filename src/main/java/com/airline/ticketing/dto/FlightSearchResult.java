package com.airline.ticketing.dto;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * A single flight returned by search. Identified for downstream calls (seat map / booking)
 * by the (scheduleId, flightDate) pair.
 */
public record FlightSearchResult(
        Long scheduleId,
        String flightNumber,
        String sourceAirportCode,
        String destinationAirportCode,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate flightDate,
        @JsonFormat(pattern = "HH:mm") LocalTime departureTime,
        @JsonFormat(pattern = "HH:mm") LocalTime arrivalTime,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate arrivalDate,
        String aircraftType,
        int totalSeats,
        int availableSeats
) {
}
