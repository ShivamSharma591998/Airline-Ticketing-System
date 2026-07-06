package com.airline.ticketing.dto;

import com.airline.ticketing.domain.Booking;
import com.airline.ticketing.domain.BookingSeat;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Result of creating / looking up / cancelling a booking. */
public record BookingResponse(
        String pnr,
        String flightNumber,
        @JsonFormat(pattern = "yyyy-MM-dd") LocalDate flightDate,
        String sourceAirportCode,
        String destinationAirportCode,
        int passengerCount,
        List<SeatAssignment> seats,
        String status,
        Instant createdAt,
        Instant cancelledAt
) {
    public record SeatAssignment(String seat, String passengerName, String status) {
    }

    public static BookingResponse from(Booking booking) {
        var schedule = booking.getFlightInstance().getSchedule();
        List<SeatAssignment> seatAssignments = booking.getSeats().stream()
                .sorted(Comparator.comparing(BookingSeat::getSeatLabel))
                .map(s -> new SeatAssignment(s.getSeatLabel(), s.getPassengerName(), s.getStatus().name()))
                .toList();

        return new BookingResponse(
                booking.getPnr(),
                schedule.getFlightNumber(),
                booking.getFlightInstance().getFlightDate(),
                schedule.getSourceAirport().getCode(),
                schedule.getDestinationAirport().getCode(),
                booking.getPassengerCount(),
                seatAssignments,
                booking.getStatus().name(),
                booking.getCreatedAt(),
                booking.getCancelledAt()
        );
    }
}
