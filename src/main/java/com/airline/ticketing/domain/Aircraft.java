package com.airline.ticketing.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A physical aircraft configuration. Reference data — seeded, not managed via API.
 *
 * <p>The seat map is described compactly by {@code seatRows} (number of rows) and
 * {@code seatLetters} (the column letters present in every row, e.g. {@code "ABCDEF"}).
 * Concrete seat labels ("1A" .. "30F") are derived from these two fields — see
 * {@code SeatMapService}. The seat map is fixed for the life of the aircraft.
 */
@Entity
@Table(name = "aircraft")
public class Aircraft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "aircraft_type", nullable = false)
    private String aircraftType;

    /** Number of seat rows (rows are numbered 1..seatRows). */
    @Column(name = "seat_rows", nullable = false)
    private int seatRows;

    /** Column letters present in each row, e.g. "ABCDEF". Order defines display order. */
    @Column(name = "seat_letters", nullable = false)
    private String seatLetters;

    protected Aircraft() {
        // required by JPA
    }

    public Aircraft(String aircraftType, int seatRows, String seatLetters) {
        this.aircraftType = aircraftType;
        this.seatRows = seatRows;
        this.seatLetters = seatLetters;
    }

    /** Total seat capacity = rows * columns. */
    public int getCapacity() {
        return seatRows * seatLetters.length();
    }

    public Long getId() {
        return id;
    }

    public String getAircraftType() {
        return aircraftType;
    }

    public int getSeatRows() {
        return seatRows;
    }

    public String getSeatLetters() {
        return seatLetters;
    }
}
