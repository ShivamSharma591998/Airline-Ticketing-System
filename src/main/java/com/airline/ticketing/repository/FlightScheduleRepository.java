package com.airline.ticketing.repository;

import com.airline.ticketing.domain.FlightSchedule;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

public interface FlightScheduleRepository extends JpaRepository<FlightSchedule, Long> {

    boolean existsByFlightNumber(String flightNumber);

    Optional<FlightSchedule> findByFlightNumber(String flightNumber);

    /**
     * Schedule matching for search: flights on the given route whose days-of-operation
     * include the travel day-of-week. Day matching is done with a portable JPQL
     * {@code MEMBER OF} against the {@code schedule_day_of_operation} collection table.
     */
    @Query("""
            select s from FlightSchedule s
            where s.sourceAirport.code = :source
              and s.destinationAirport.code = :destination
              and :dayOfWeek member of s.daysOfOperation
            order by s.departureTime asc
            """)
    List<FlightSchedule> findOperatingFlights(@Param("source") String source,
                                              @Param("destination") String destination,
                                              @Param("dayOfWeek") DayOfWeek dayOfWeek);
}
