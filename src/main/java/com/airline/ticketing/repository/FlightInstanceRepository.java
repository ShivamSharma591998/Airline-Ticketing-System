package com.airline.ticketing.repository;

import com.airline.ticketing.domain.FlightInstance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;

public interface FlightInstanceRepository extends JpaRepository<FlightInstance, Long> {

    Optional<FlightInstance> findByScheduleIdAndFlightDate(Long scheduleId, LocalDate flightDate);

    /**
     * Race-safe lazy materialization. {@code ON CONFLICT DO NOTHING} makes concurrent first-time
     * bookings safe without raising an exception (which on PostgreSQL would abort the transaction):
     * one inserter wins, the other becomes a no-op, and both then read the same committed row.
     */
    @Modifying
    @Query(value = """
            INSERT INTO flight_instance (schedule_id, flight_date, status, created_at)
            VALUES (:scheduleId, :flightDate, 'SCHEDULED', now())
            ON CONFLICT (schedule_id, flight_date) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(@Param("scheduleId") Long scheduleId, @Param("flightDate") LocalDate flightDate);

    /**
     * Acquire a pessimistic write lock (SELECT ... FOR UPDATE) on a flight instance.
     * All seat selection for a flight is serialized through this row lock, which — together
     * with the partial unique index on booking_seat — guarantees seat consistency under
     * concurrent booking requests.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select fi from FlightInstance fi where fi.id = :id")
    Optional<FlightInstance> findByIdForUpdate(@Param("id") Long id);
}
