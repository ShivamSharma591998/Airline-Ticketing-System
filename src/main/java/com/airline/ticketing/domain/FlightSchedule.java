package com.airline.ticketing.domain;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.Set;

/**
 * A recurring flight template defined by the back office. A schedule is NOT a bookable
 * unit on its own — it produces a bookable {@link FlightInstance} for every date within
 * the booking window whose day-of-week is in {@link #daysOfOperation}.
 *
 * <p>Departure/arrival are stored as UTC times-of-day. {@code arrivalDayOffset} captures
 * flights that land on a later calendar day (e.g. red-eye: offset = 1).
 */
@Entity
@Table(name = "flight_schedule")
public class FlightSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "flight_number", nullable = false, unique = true)
    private String flightNumber;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "source_airport_code", nullable = false)
    private Airport sourceAirport;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "destination_airport_code", nullable = false)
    private Airport destinationAirport;

    @Column(name = "departure_time", nullable = false)
    private LocalTime departureTime;

    @Column(name = "arrival_time", nullable = false)
    private LocalTime arrivalTime;

    /** Number of calendar days added to the departure date to obtain the arrival date. */
    @Column(name = "arrival_day_offset", nullable = false)
    private int arrivalDayOffset;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "aircraft_id", nullable = false)
    private Aircraft aircraft;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "schedule_day_of_operation",
            joinColumns = @JoinColumn(name = "schedule_id"))
    @Column(name = "day_of_week", nullable = false, length = 10)
    @Enumerated(EnumType.STRING)
    private Set<DayOfWeek> daysOfOperation = EnumSet.noneOf(DayOfWeek.class);

    protected FlightSchedule() {
        // required by JPA
    }

    public FlightSchedule(String flightNumber, Airport sourceAirport, Airport destinationAirport,
                          LocalTime departureTime, LocalTime arrivalTime, int arrivalDayOffset,
                          Aircraft aircraft, Set<DayOfWeek> daysOfOperation) {
        this.flightNumber = flightNumber;
        this.sourceAirport = sourceAirport;
        this.destinationAirport = destinationAirport;
        this.departureTime = departureTime;
        this.arrivalTime = arrivalTime;
        this.arrivalDayOffset = arrivalDayOffset;
        this.aircraft = aircraft;
        this.daysOfOperation = EnumSet.copyOf(daysOfOperation);
    }

    /** True if this schedule produces a flight on the given date. */
    public boolean operatesOn(LocalDate date) {
        return daysOfOperation.contains(date.getDayOfWeek());
    }

    public Long getId() {
        return id;
    }

    public String getFlightNumber() {
        return flightNumber;
    }

    public Airport getSourceAirport() {
        return sourceAirport;
    }

    public Airport getDestinationAirport() {
        return destinationAirport;
    }

    public LocalTime getDepartureTime() {
        return departureTime;
    }

    public LocalTime getArrivalTime() {
        return arrivalTime;
    }

    public int getArrivalDayOffset() {
        return arrivalDayOffset;
    }

    public Aircraft getAircraft() {
        return aircraft;
    }

    public Set<DayOfWeek> getDaysOfOperation() {
        return daysOfOperation;
    }
}
