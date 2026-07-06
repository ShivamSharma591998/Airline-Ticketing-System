package com.airline.ticketing.domain;

/** Operational state of a materialized flight instance. */
public enum FlightInstanceStatus {
    /** Bookable. Default when an instance is materialized. */
    SCHEDULED,
    /** Flight instance was cancelled by the airline (out of scope to trigger, modelled for completeness). */
    CANCELLED
}
