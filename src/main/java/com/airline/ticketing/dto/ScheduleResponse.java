package com.airline.ticketing.dto;

import com.airline.ticketing.domain.FlightSchedule;
import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public record ScheduleResponse(
        Long scheduleId,
        String flightNumber,
        String sourceAirportCode,
        String destinationAirportCode,
        @JsonFormat(pattern = "HH:mm") LocalTime departureTime,
        @JsonFormat(pattern = "HH:mm") LocalTime arrivalTime,
        int arrivalDayOffset,
        Long aircraftId,
        String aircraftType,
        Set<DayOfWeek> daysOfOperation
) {
    public static ScheduleResponse from(FlightSchedule s) {
        return new ScheduleResponse(
                s.getId(),
                s.getFlightNumber(),
                s.getSourceAirport().getCode(),
                s.getDestinationAirport().getCode(),
                s.getDepartureTime(),
                s.getArrivalTime(),
                s.getArrivalDayOffset(),
                s.getAircraft().getId(),
                s.getAircraft().getAircraftType(),
                s.getDaysOfOperation()
        );
    }

    public static List<ScheduleResponse> from(List<FlightSchedule> schedules) {
        return schedules.stream().map(ScheduleResponse::from).collect(Collectors.toList());
    }
}
