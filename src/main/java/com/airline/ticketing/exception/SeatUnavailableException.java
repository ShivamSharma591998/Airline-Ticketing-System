package com.airline.ticketing.exception;

import java.util.List;

/**
 * Thrown when one or more requested seats are already held by another booking.
 * Maps to HTTP 409 Conflict — the signal a client should re-fetch the seat map and retry.
 */
public class SeatUnavailableException extends RuntimeException {

    private final List<String> unavailableSeats;

    public SeatUnavailableException(List<String> unavailableSeats) {
        super("Seat(s) already booked: " + String.join(", ", unavailableSeats));
        this.unavailableSeats = unavailableSeats;
    }

    public List<String> getUnavailableSeats() {
        return unavailableSeats;
    }
}
