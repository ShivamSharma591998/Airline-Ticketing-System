package com.airline.ticketing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

/**
 * A concrete, bookable occurrence of a {@link FlightSchedule} on a specific date.
 *
 * <p><b>Hybrid materialization:</b> instances are NOT pre-generated for all 365 days.
 * Search and seat-map views derive instance data on the fly from the schedule. A row in
 * this table is created lazily — only when the first booking for that (schedule, date)
 * is made — via a get-or-create guarded by the {@code (schedule_id, flight_date)} unique
 * constraint. This keeps the table small (only flights that have activity) while still
 * giving bookings a stable FK target to lock on.
 */
@Entity
@Table(name = "flight_instance",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_flight_instance_schedule_date",
                columnNames = {"schedule_id", "flight_date"}))
public class FlightInstance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "schedule_id", nullable = false)
    private FlightSchedule schedule;

    @Column(name = "flight_date", nullable = false)
    private java.time.LocalDate flightDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private FlightInstanceStatus status = FlightInstanceStatus.SCHEDULED;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected FlightInstance() {
        // required by JPA
    }

    public FlightInstance(FlightSchedule schedule, java.time.LocalDate flightDate) {
        this.schedule = schedule;
        this.flightDate = flightDate;
        this.status = FlightInstanceStatus.SCHEDULED;
        this.createdAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public FlightSchedule getSchedule() {
        return schedule;
    }

    public java.time.LocalDate getFlightDate() {
        return flightDate;
    }

    public FlightInstanceStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
