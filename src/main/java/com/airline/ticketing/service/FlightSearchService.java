package com.airline.ticketing.service;

import com.airline.ticketing.domain.FlightSchedule;
import com.airline.ticketing.domain.SeatStatus;
import com.airline.ticketing.dto.FlightSearchResult;
import com.airline.ticketing.repository.BookingSeatRepository;
import com.airline.ticketing.repository.FlightScheduleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Flight search. Instances are NOT materialized to answer a search — results are derived
 * dynamically from schedules that operate on the requested date (hybrid strategy).
 *
 * <p>Available seats = aircraft capacity − seats currently held for that (schedule, date).
 * The held count query returns 0 when no instance/bookings exist yet, so un-materialized
 * flights correctly report full availability.
 */
@Service
public class FlightSearchService {

    private final FlightScheduleRepository scheduleRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BookingWindow bookingWindow;

    public FlightSearchService(FlightScheduleRepository scheduleRepository,
                               BookingSeatRepository bookingSeatRepository,
                               BookingWindow bookingWindow) {
        this.scheduleRepository = scheduleRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.bookingWindow = bookingWindow;
    }

    @Transactional(readOnly = true)
    public List<FlightSearchResult> search(String source, String destination, LocalDate date) {
        bookingWindow.validateWithinWindow(date);

        String src = source.trim().toUpperCase();
        String dst = destination.trim().toUpperCase();

        List<FlightSchedule> schedules =
                scheduleRepository.findOperatingFlights(src, dst, date.getDayOfWeek());

        List<FlightSearchResult> results = new ArrayList<>(schedules.size());
        for (FlightSchedule s : schedules) {
            int capacity = s.getAircraft().getCapacity();
            long held = bookingSeatRepository.countHeldSeats(s.getId(), date, SeatStatus.BOOKED);
            int available = capacity - (int) held;

            results.add(new FlightSearchResult(
                    s.getId(),
                    s.getFlightNumber(),
                    s.getSourceAirport().getCode(),
                    s.getDestinationAirport().getCode(),
                    date,
                    s.getDepartureTime(),
                    s.getArrivalTime(),
                    date.plusDays(s.getArrivalDayOffset()),
                    s.getAircraft().getAircraftType(),
                    capacity,
                    available));
        }
        return results;
    }
}
