package com.airline.ticketing.exception;

/** Thrown for business/domain validation failures (bad date window, invalid seat, etc.). Maps to HTTP 400. */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}
