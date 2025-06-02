package com.srivar.ticketbooking.dto;

import jakarta.validation.constraints.NotNull;

public record CreateBookingRequest(
    @NotNull(message = "Seat ID is required")
    Long seatId
) {
}
