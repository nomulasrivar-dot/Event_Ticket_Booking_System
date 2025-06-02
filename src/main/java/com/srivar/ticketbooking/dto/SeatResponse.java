package com.srivar.ticketbooking.dto;

import com.srivar.ticketbooking.entity.Seat;
import com.srivar.ticketbooking.entity.SeatStatus;

import java.math.BigDecimal;

public record SeatResponse(
    Long id,
    Long eventId,
    String seatNumber,
    BigDecimal price,
    SeatStatus status
) {
    public static SeatResponse from(Seat seat) {
        return new SeatResponse(
            seat.getId(),
            seat.getEvent().getId(),
            seat.getSeatNumber(),
            seat.getPrice(),
            seat.getStatus()
        );
    }
}
