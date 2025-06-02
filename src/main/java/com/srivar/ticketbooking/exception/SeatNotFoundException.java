package com.srivar.ticketbooking.exception;

public class SeatNotFoundException extends ResourceNotFoundException {
    public SeatNotFoundException(Long seatId) {
        super("Seat not found with id: " + seatId);
    }
}
