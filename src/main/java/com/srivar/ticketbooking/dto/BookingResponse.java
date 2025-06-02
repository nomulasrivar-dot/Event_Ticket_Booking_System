package com.srivar.ticketbooking.dto;

import com.srivar.ticketbooking.entity.Booking;
import com.srivar.ticketbooking.entity.BookingStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingResponse(
    Long id,
    Long seatId,
    String seatNumber,
    BigDecimal price,
    Long eventId,
    String eventName,
    String venue,
    LocalDateTime eventDate,
    BookingStatus status,
    LocalDateTime bookedAt
) {
    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
            booking.getId(),
            booking.getSeat().getId(),
            booking.getSeat().getSeatNumber(),
            booking.getSeat().getPrice(),
            booking.getSeat().getEvent().getId(),
            booking.getSeat().getEvent().getName(),
            booking.getSeat().getEvent().getVenue(),
            booking.getSeat().getEvent().getEventDate(),
            booking.getStatus(),
            booking.getBookedAt()
        );
    }
}
