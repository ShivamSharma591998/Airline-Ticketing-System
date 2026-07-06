package com.airline.ticketing.domain;

/**
 * State of an individual seat assignment.
 *
 * <p>The partial unique index {@code (flight_instance_id, seat_label) WHERE status = 'BOOKED'}
 * guarantees at most one BOOKED row per seat per flight, while allowing RELEASED rows to
 * remain for audit and the seat to be re-sold.
 */
public enum SeatStatus {
    BOOKED,
    RELEASED
}
