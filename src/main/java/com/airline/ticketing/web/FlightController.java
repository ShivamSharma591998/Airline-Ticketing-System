package com.airline.ticketing.web;

import com.airline.ticketing.dto.FlightSearchResult;
import com.airline.ticketing.dto.SeatMapResponse;
import com.airline.ticketing.service.FlightSearchService;
import com.airline.ticketing.service.SeatMapService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/** Customer-facing flight search and seat-map APIs. */
@RestController
@RequestMapping("/api/flights")
public class FlightController {

    private final FlightSearchService flightSearchService;
    private final SeatMapService seatMapService;

    public FlightController(FlightSearchService flightSearchService, SeatMapService seatMapService) {
        this.flightSearchService = flightSearchService;
        this.seatMapService = seatMapService;
    }

    /** GET /api/flights/search?source=DXB&destination=LHR&date=2026-07-10 */
    @GetMapping("/search")
    public List<FlightSearchResult> search(
            @RequestParam String source,
            @RequestParam String destination,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return flightSearchService.search(source, destination, date);
    }

    /** GET /api/flights/{scheduleId}/seatmap?date=2026-07-10 */
    @GetMapping("/{scheduleId}/seatmap")
    public SeatMapResponse seatMap(
            @PathVariable Long scheduleId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return seatMapService.getSeatMap(scheduleId, date);
    }
}
