package com.airline.ticketing.service;

import com.airline.ticketing.domain.FlightInstance;
import com.airline.ticketing.domain.FlightSchedule;
import com.airline.ticketing.repository.FlightInstanceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Lazy materialization of flight instances (the "hybrid" strategy).
 *
 * <p>A {@code flight_instance} row is created the first time a {@code (schedule, date)} is booked.
 * Concurrency between two first-time bookings is resolved by the {@code (schedule_id, flight_date)}
 * unique constraint via an {@code INSERT ... ON CONFLICT DO NOTHING} upsert: the insert never raises
 * (so it cannot abort the surrounding transaction), then the committed row is read back.
 */
@Service
public class FlightInstanceService {

    private static final Logger log = LoggerFactory.getLogger(FlightInstanceService.class);

    private final FlightInstanceRepository flightInstanceRepository;

    public FlightInstanceService(FlightInstanceRepository flightInstanceRepository) {
        this.flightInstanceRepository = flightInstanceRepository;
    }

    /** Returns the existing instance for (schedule, date), creating it if absent. */
    @Transactional
    public FlightInstance getOrCreate(FlightSchedule schedule, LocalDate flightDate) {
        FlightInstance existing = flightInstanceRepository
                .findByScheduleIdAndFlightDate(schedule.getId(), flightDate)
                .orElse(null);
        if (existing != null) {
            return existing;
        }

        flightInstanceRepository.insertIfAbsent(schedule.getId(), flightDate);
        log.info("Materialized flight instance for {} on {}", schedule.getFlightNumber(), flightDate);

        return flightInstanceRepository
                .findByScheduleIdAndFlightDate(schedule.getId(), flightDate)
                .orElseThrow(() -> new IllegalStateException(
                        "Flight instance upsert failed for schedule %d on %s"
                                .formatted(schedule.getId(), flightDate)));
    }
}
