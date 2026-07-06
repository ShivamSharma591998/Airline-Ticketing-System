package com.airline.ticketing.service;

import com.airline.ticketing.domain.Booking;
import com.airline.ticketing.domain.BookingSeat;
import com.airline.ticketing.domain.BookingStatus;
import com.airline.ticketing.domain.FlightInstance;
import com.airline.ticketing.domain.FlightSchedule;
import com.airline.ticketing.domain.SeatStatus;
import com.airline.ticketing.dto.CreateBookingRequest;
import com.airline.ticketing.exception.ResourceNotFoundException;
import com.airline.ticketing.exception.SeatUnavailableException;
import com.airline.ticketing.exception.ValidationException;
import com.airline.ticketing.repository.BookingRepository;
import com.airline.ticketing.repository.BookingSeatRepository;
import com.airline.ticketing.repository.FlightInstanceRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Booking and cancellation use cases — the transactional heart of the system.
 *
 * <h2>Concurrency strategy</h2>
 * Seat consistency under concurrent requests is guaranteed by two layers:
 * <ol>
 *   <li><b>Pessimistic row lock</b> — each booking acquires {@code SELECT ... FOR UPDATE}
 *       on the target {@link FlightInstance}. All seat selection for a given flight is thereby
 *       serialized: a second booking for the same flight blocks until the first commits, so the
 *       "is this seat taken?" check and the insert are effectively atomic.</li>
 *   <li><b>Partial unique index</b> — {@code (flight_instance_id, seat_label) WHERE status='BOOKED'}
 *       makes a double-booking physically impossible at the storage layer, as a defense-in-depth
 *       backstop independent of application logic.</li>
 * </ol>
 * The whole operation runs in a single transaction; any failure rolls back atomically.
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);
    private static final int MAX_PNR_ATTEMPTS = 5;

    private final ScheduleService scheduleService;
    private final FlightInstanceService flightInstanceService;
    private final FlightInstanceRepository flightInstanceRepository;
    private final BookingRepository bookingRepository;
    private final BookingSeatRepository bookingSeatRepository;
    private final BookingWindow bookingWindow;
    private final PnrGenerator pnrGenerator;

    public BookingService(ScheduleService scheduleService,
                          FlightInstanceService flightInstanceService,
                          FlightInstanceRepository flightInstanceRepository,
                          BookingRepository bookingRepository,
                          BookingSeatRepository bookingSeatRepository,
                          BookingWindow bookingWindow,
                          PnrGenerator pnrGenerator) {
        this.scheduleService = scheduleService;
        this.flightInstanceService = flightInstanceService;
        this.flightInstanceRepository = flightInstanceRepository;
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.bookingWindow = bookingWindow;
        this.pnrGenerator = pnrGenerator;
    }

    @Transactional
    public Booking book(CreateBookingRequest request) {
        FlightSchedule schedule = scheduleService.getSchedule(request.scheduleId());

        // ---- Validation (fail fast, before touching inventory) ----
        bookingWindow.validateWithinWindow(request.flightDate());
        if (!schedule.operatesOn(request.flightDate())) {
            throw new ValidationException(
                    "Flight %s does not operate on %s (%s)".formatted(
                            schedule.getFlightNumber(), request.flightDate(), request.flightDate().getDayOfWeek()));
        }

        List<String> requestedSeats = normalizeAndValidateSeats(schedule, request);

        // ---- Lazy materialize the instance (race-safe upsert), then lock it ----
        FlightInstance instance =
                flightInstanceService.getOrCreate(schedule, request.flightDate());

        // Pessimistic write lock: serializes all seat selection for this flight instance.
        FlightInstance locked = flightInstanceRepository.findByIdForUpdate(instance.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Flight instance disappeared: " + instance.getId()));

        // ---- Conflict check under the lock ----
        List<String> taken = bookingSeatRepository.findHeldSeatLabels(
                locked.getId(), SeatStatus.BOOKED, requestedSeats);
        if (!taken.isEmpty()) {
            throw new SeatUnavailableException(taken);
        }

        // ---- Create booking + seat holds ----
        Booking booking = new Booking(uniquePnr(), locked);
        for (CreateBookingRequest.PassengerSeat ps : request.passengers()) {
            String seatLabel = ps.seat().trim().toUpperCase();
            booking.addSeat(new BookingSeat(locked, seatLabel, ps.name().trim()));
        }

        Booking saved = bookingRepository.save(booking);
        log.info("Created booking {} on {} {} — seats {}",
                saved.getPnr(), schedule.getFlightNumber(), request.flightDate(), requestedSeats);
        return saved;
    }

    @Transactional(readOnly = true)
    public Booking getByPnr(String pnr) {
        return bookingRepository.findByPnr(pnr.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + pnr));
    }

    /**
     * Cancel a booking: flip status to CANCELLED and release all held seats (RELEASED),
     * which immediately frees them for re-booking. Idempotent — cancelling an already
     * cancelled booking returns its current state without error.
     */
    @Transactional
    public Booking cancel(String pnr) {
        Booking booking = bookingRepository.findByPnr(pnr.trim().toUpperCase())
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + pnr));

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            log.info("Booking {} already cancelled — no-op", booking.getPnr());
            return booking;
        }

        booking.cancel();
        Booking saved = bookingRepository.save(booking);
        log.info("Cancelled booking {} — released {} seat(s)", saved.getPnr(), saved.getSeats().size());
        return saved;
    }

    // ---- helpers ----

    /** Normalize seat labels, reject duplicates in the request, and validate against the aircraft map. */
    private List<String> normalizeAndValidateSeats(FlightSchedule schedule, CreateBookingRequest request) {
        Set<String> validLabels = SeatMapCalculator.validSeatLabels(schedule.getAircraft());
        List<String> seats = new ArrayList<>(request.passengers().size());
        Set<String> seen = new LinkedHashSet<>();

        for (CreateBookingRequest.PassengerSeat ps : request.passengers()) {
            String label = ps.seat().trim().toUpperCase();
            if (!validLabels.contains(label)) {
                throw new ValidationException(
                        "Invalid seat '%s' for aircraft %s".formatted(label, schedule.getAircraft().getAircraftType()));
            }
            if (!seen.add(label)) {
                throw new ValidationException("Duplicate seat in request: " + label);
            }
            seats.add(label);
        }
        return seats;
    }

    private String uniquePnr() {
        for (int i = 0; i < MAX_PNR_ATTEMPTS; i++) {
            String candidate = pnrGenerator.generate();
            if (!bookingRepository.existsByPnr(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique PNR after " + MAX_PNR_ATTEMPTS + " attempts");
    }
}
