package com.airline.ticketing.service;

import com.airline.ticketing.domain.Aircraft;
import com.airline.ticketing.domain.Airport;
import com.airline.ticketing.domain.FlightSchedule;
import com.airline.ticketing.dto.CreateScheduleRequest;
import com.airline.ticketing.exception.ResourceNotFoundException;
import com.airline.ticketing.exception.ValidationException;
import com.airline.ticketing.repository.AircraftRepository;
import com.airline.ticketing.repository.AirportRepository;
import com.airline.ticketing.repository.FlightScheduleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Back-office use cases: create and read flight schedules. */
@Service
public class ScheduleService {

    private static final Logger log = LoggerFactory.getLogger(ScheduleService.class);

    private final FlightScheduleRepository scheduleRepository;
    private final AirportRepository airportRepository;
    private final AircraftRepository aircraftRepository;

    public ScheduleService(FlightScheduleRepository scheduleRepository,
                           AirportRepository airportRepository,
                           AircraftRepository aircraftRepository) {
        this.scheduleRepository = scheduleRepository;
        this.airportRepository = airportRepository;
        this.aircraftRepository = aircraftRepository;
    }

    @Transactional
    public FlightSchedule createSchedule(CreateScheduleRequest request) {
        String source = request.sourceAirportCode().trim().toUpperCase();
        String destination = request.destinationAirportCode().trim().toUpperCase();

        if (source.equals(destination)) {
            throw new ValidationException("sourceAirportCode and destinationAirportCode must differ");
        }
        if (scheduleRepository.existsByFlightNumber(request.flightNumber())) {
            throw new ValidationException("flightNumber '" + request.flightNumber() + "' already exists");
        }

        Airport sourceAirport = airportRepository.findById(source)
                .orElseThrow(() -> new ResourceNotFoundException("Airport not found: " + source));
        Airport destinationAirport = airportRepository.findById(destination)
                .orElseThrow(() -> new ResourceNotFoundException("Airport not found: " + destination));
        Aircraft aircraft = aircraftRepository.findById(request.aircraftId())
                .orElseThrow(() -> new ResourceNotFoundException("Aircraft not found: " + request.aircraftId()));

        FlightSchedule schedule = new FlightSchedule(
                request.flightNumber().trim(),
                sourceAirport,
                destinationAirport,
                request.departureTime(),
                request.arrivalTime(),
                request.arrivalDayOffsetOrZero(),
                aircraft,
                request.daysOfOperation());

        FlightSchedule saved = scheduleRepository.save(schedule);
        log.info("Created schedule {} ({} -> {}) on {} using aircraft {}",
                saved.getFlightNumber(), source, destination, saved.getDaysOfOperation(), aircraft.getAircraftType());
        return saved;
    }

    @Transactional(readOnly = true)
    public List<FlightSchedule> listSchedules() {
        return scheduleRepository.findAll();
    }

    @Transactional(readOnly = true)
    public FlightSchedule getSchedule(Long id) {
        return scheduleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule not found: " + id));
    }
}
