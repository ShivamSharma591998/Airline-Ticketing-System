package com.airline.ticketing.dto;

import com.airline.ticketing.domain.Aircraft;

public record AircraftResponse(Long id, String aircraftType, int seatRows, String seatLetters, int capacity) {
    public static AircraftResponse from(Aircraft a) {
        return new AircraftResponse(a.getId(), a.getAircraftType(), a.getSeatRows(), a.getSeatLetters(), a.getCapacity());
    }
}
