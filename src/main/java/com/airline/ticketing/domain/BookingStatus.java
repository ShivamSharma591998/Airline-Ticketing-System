package com.airline.ticketing.domain;

/** Lifecycle state of a booking. */
public enum BookingStatus {
    /** Seats are held for the passengers on the flight instance. */
    CONFIRMED,
    /** Booking has been cancelled and its seats released back to inventory. */
    CANCELLED
}
