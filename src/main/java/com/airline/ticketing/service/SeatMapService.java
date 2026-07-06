package com.airline.ticketing.service;

import com.airline.ticketing.domain.FlightInstance;
import com.airline.ticketing.domain.FlightSchedule;
import com.airline.ticketing.domain.SeatStatus;
import com.airline.ticketing.dto.SeatMapResponse;
import com.airline.ticketing.exception.ValidationException;
import com.airline.ticketing.repository.BookingSeatRepository;
import com.airline.ticketing.repository.FlightInstanceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Builds the real-time seat map for a flight instance. Read-only and does NOT materialize
 * an instance: if none exists yet, every seat is AVAILABLE.
 */
@Service
public class SeatMapService {

    private final ScheduleService scheduleService;
    private final FlightInstanceRepository flightInstanceRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BookingWindow bookingWindow;

    public SeatMapService(ScheduleService scheduleService,
                          FlightInstanceRepository flightInstanceRepository,
                          BookingSeatRepository bookingSeatRepository,
                          BookingWindow bookingWindow) {
        this.scheduleService = scheduleService;
        this.flightInstanceRepository = flightInstanceRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.bookingWindow = bookingWindow;
    }

    @Transactional(readOnly = true)
    public SeatMapResponse getSeatMap(Long scheduleId, LocalDate date) {
        FlightSchedule schedule = scheduleService.getSchedule(scheduleId);
        bookingWindow.validateWithinWindow(date);

        if (!schedule.operatesOn(date)) {
            throw new ValidationException(
                    "Flight %s does not operate on %s (%s)"
                            .formatted(schedule.getFlightNumber(), date, date.getDayOfWeek()));
        }

        Optional<FlightInstance> instance =
                flightInstanceRepository.findByScheduleIdAndFlightDate(scheduleId, date);

        Set<String> bookedSeats = instance
                .map(fi -> new HashSet<>(bookingSeatRepository
                        .findSeatLabelsByInstanceAndStatus(fi.getId(), SeatStatus.BOOKED)))
                .orElseGet(HashSet::new);

        List<String> allSeats = SeatMapCalculator.allSeats(schedule.getAircraft());
        List<SeatMapResponse.SeatView> seatViews = allSeats.stream()
                .map(label -> new SeatMapResponse.SeatView(
                        label, bookedSeats.contains(label) ? "BOOKED" : "AVAILABLE"))
                .toList();

        int total = allSeats.size();
        int available = total - bookedSeats.size();

        return new SeatMapResponse(
                scheduleId,
                schedule.getFlightNumber(),
                date,
                schedule.getAircraft().getAircraftType(),
                total,
                available,
                seatViews);
    }
}
