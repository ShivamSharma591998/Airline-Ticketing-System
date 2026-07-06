package com.airline.ticketing.repository;

import com.airline.ticketing.domain.BookingSeat;
import com.airline.ticketing.domain.SeatStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface BookingSeatRepository extends JpaRepository<BookingSeat, Long> {

    /** Labels of seats currently held (BOOKED) on a materialized flight instance. */
    @Query("""
            select bs.seatLabel from BookingSeat bs
            where bs.flightInstance.id = :instanceId
              and bs.status = :status
            """)
    List<String> findSeatLabelsByInstanceAndStatus(@Param("instanceId") Long instanceId,
                                                    @Param("status") SeatStatus status);

    /** Of the requested labels, which are already held on the instance (used for conflict detection). */
    @Query("""
            select bs.seatLabel from BookingSeat bs
            where bs.flightInstance.id = :instanceId
              and bs.status = :status
              and bs.seatLabel in :labels
            """)
    List<String> findHeldSeatLabels(@Param("instanceId") Long instanceId,
                                    @Param("status") SeatStatus status,
                                    @Param("labels") Collection<String> labels);

    /**
     * Count seats currently held for a (schedule, date) pair. Works whether or not the
     * flight instance has been materialized (returns 0 when there is no instance/rows).
     * Used by search to compute available-seat counts without forcing materialization.
     */
    @Query("""
            select count(bs) from BookingSeat bs
            where bs.flightInstance.schedule.id = :scheduleId
              and bs.flightInstance.flightDate = :flightDate
              and bs.status = :status
            """)
    long countHeldSeats(@Param("scheduleId") Long scheduleId,
                        @Param("flightDate") LocalDate flightDate,
                        @Param("status") SeatStatus status);
}
