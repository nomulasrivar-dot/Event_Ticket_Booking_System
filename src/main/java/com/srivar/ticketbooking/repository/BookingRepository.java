package com.srivar.ticketbooking.repository;

import com.srivar.ticketbooking.entity.Booking;
import com.srivar.ticketbooking.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    @Query("select b from Booking b "
        + "join fetch b.seat s "
        + "join fetch s.event e "
        + "where b.user.id = :userId "
        + "order by b.bookedAt desc")
    List<Booking> findByUserIdWithDetails(@Param("userId") Long userId);

    long countBySeatIdAndStatus(Long seatId, BookingStatus status);
}
