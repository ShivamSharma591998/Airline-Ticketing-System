package com.airline.ticketing.web;

import com.airline.ticketing.dto.AircraftResponse;
import com.airline.ticketing.dto.AirportResponse;
import com.airline.ticketing.repository.AircraftRepository;
import com.airline.ticketing.repository.AirportRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only access to seeded reference data (airports, aircraft). Useful for demos and for
 * discovering valid codes/IDs before creating schedules or bookings. CRUD is out of scope.
 */
@RestController
@RequestMapping("/api")
public class ReferenceDataController {

    private final AirportRepository airportRepository;
    private final AircraftRepository aircraftRepository;

    public ReferenceDataController(AirportRepository airportRepository, AircraftRepository aircraftRepository) {
        this.airportRepository = airportRepository;
        this.aircraftRepository = aircraftRepository;
    }

    @GetMapping("/airports")
    public List<AirportResponse> airports() {
        return airportRepository.findAll().stream().map(AirportResponse::from).toList();
    }

    @GetMapping("/aircraft")
    public List<AircraftResponse> aircraft() {
        return aircraftRepository.findAll().stream().map(AircraftResponse::from).toList();
    }
}
