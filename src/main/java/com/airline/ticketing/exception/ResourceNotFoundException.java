package com.airline.ticketing.exception;

/** Thrown when a referenced entity (airport, aircraft, schedule, booking) does not exist. Maps to HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
