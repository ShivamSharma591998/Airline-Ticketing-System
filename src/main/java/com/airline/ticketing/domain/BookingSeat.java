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

/**
 * A single seat held by a {@link Booking} on a {@link FlightInstance}.
 *
 * <p>{@code flightInstance} is denormalized onto this row (rather than only reachable via
 * the booking) so that the database can enforce the core invariant directly with a
 * <b>partial unique index</b>:
 * <pre>{@code (flight_instance_id, seat_label) WHERE status = 'BOOKED'}</pre>
 * This makes double-booking impossible at the storage layer regardless of application logic.
 */
@Entity
@Table(name = "booking_seat")
public class BookingSeat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "flight_instance_id", nullable = false)
    private FlightInstance flightInstance;

    @Column(name = "seat_label", nullable = false, length = 5)
    private String seatLabel;

    @Column(name = "passenger_name", nullable = false)
    private String passengerName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SeatStatus status = SeatStatus.BOOKED;

    protected BookingSeat() {
        // required by JPA
    }

    public BookingSeat(FlightInstance flightInstance, String seatLabel, String passengerName) {
        this.flightInstance = flightInstance;
        this.seatLabel = seatLabel;
        this.passengerName = passengerName;
        this.status = SeatStatus.BOOKED;
    }

    public void release() {
        this.status = SeatStatus.RELEASED;
    }

    void setBooking(Booking booking) {
        this.booking = booking;
    }

    public Long getId() {
        return id;
    }

    public Booking getBooking() {
        return booking;
    }

    public FlightInstance getFlightInstance() {
        return flightInstance;
    }

    public String getSeatLabel() {
        return seatLabel;
    }

    public String getPassengerName() {
        return passengerName;
    }

    public SeatStatus getStatus() {
        return status;
    }
}
