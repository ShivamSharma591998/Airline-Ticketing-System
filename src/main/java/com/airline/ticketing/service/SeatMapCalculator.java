package com.airline.ticketing.service;

import com.airline.ticketing.domain.Aircraft;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pure functions that derive concrete seat labels from an aircraft's compact seat
 * configuration (rows + column letters). Kept dependency-free so it is trivially unit-testable.
 */
public final class SeatMapCalculator {

    private SeatMapCalculator() {
    }

    /**
     * All seat labels for an aircraft, in row-major display order: 1A,1B,...,1F,2A,...
     */
    public static List<String> allSeats(Aircraft aircraft) {
        List<String> seats = new ArrayList<>(aircraft.getCapacity());
        String letters = aircraft.getSeatLetters();
        for (int row = 1; row <= aircraft.getSeatRows(); row++) {
            for (int i = 0; i < letters.length(); i++) {
                seats.add(row + String.valueOf(letters.charAt(i)));
            }
        }
        return seats;
    }

    /** Set of all valid seat labels, for O(1) validation of requested seats. */
    public static Set<String> validSeatLabels(Aircraft aircraft) {
        return new LinkedHashSet<>(allSeats(aircraft));
    }
}
