package com.srivar.ticketbooking.repository;

import com.srivar.ticketbooking.entity.Seat;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByEventIdOrderBySeatNumberAsc(Long eventId);

    boolean existsByEventIdAndSeatNumber(Long eventId, String seatNumber);

    /**
     * Acquires a database-level row lock (SELECT ... FOR UPDATE) so concurrent
     * booking or cancellation requests for the same seat execute sequentially.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Seat s where s.id = :id")
    Optional<Seat> findForUpdate(@Param("id") Long id);
}
