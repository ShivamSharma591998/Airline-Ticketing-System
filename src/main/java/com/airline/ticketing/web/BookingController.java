package com.airline.ticketing.web;

import com.airline.ticketing.dto.BookingResponse;
import com.airline.ticketing.dto.CreateBookingRequest;
import com.airline.ticketing.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Customer-facing booking and cancellation APIs. */
@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    /** Create a booking. 201 on success, 409 if any requested seat is already taken. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse create(@Valid @RequestBody CreateBookingRequest request) {
        return BookingResponse.from(bookingService.book(request));
    }

    /** Look up a booking by its PNR. */
    @GetMapping("/{pnr}")
    public ResponseEntity<BookingResponse> get(@PathVariable String pnr) {
        return ResponseEntity.ok(BookingResponse.from(bookingService.getByPnr(pnr)));
    }

    /** Cancel a booking (idempotent) and release its seats. */
    @PostMapping("/{pnr}/cancel")
    public ResponseEntity<BookingResponse> cancel(@PathVariable String pnr) {
        return ResponseEntity.ok(BookingResponse.from(bookingService.cancel(pnr)));
    }
}
