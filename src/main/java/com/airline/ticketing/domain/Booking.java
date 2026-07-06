package com.airline.ticketing.domain;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A customer booking of one or more seats on a single {@link FlightInstance}.
 * Identified externally by its {@code pnr} (booking reference).
 */
@Entity
@Table(name = "booking")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "pnr", nullable = false, unique = true, length = 8)
    private String pnr;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "flight_instance_id", nullable = false)
    private FlightInstance flightInstance;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BookingStatus status = BookingStatus.CONFIRMED;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @OneToMany(mappedBy = "booking", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<BookingSeat> seats = new ArrayList<>();

    protected Booking() {
        // required by JPA
    }

    public Booking(String pnr, FlightInstance flightInstance) {
        this.pnr = pnr;
        this.flightInstance = flightInstance;
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = Instant.now();
    }

    public void addSeat(BookingSeat seat) {
        seat.setBooking(this);
        this.seats.add(seat);
    }

    /** Mark the booking cancelled and release all its currently-held seats. */
    public void cancel() {
        this.status = BookingStatus.CANCELLED;
        this.cancelledAt = Instant.now();
        for (BookingSeat seat : seats) {
            seat.release();
        }
    }

    public int getPassengerCount() {
        return seats.size();
    }

    public Long getId() {
        return id;
    }

    public String getPnr() {
        return pnr;
    }

    public FlightInstance getFlightInstance() {
        return flightInstance;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public List<BookingSeat> getSeats() {
        return seats;
    }
}
