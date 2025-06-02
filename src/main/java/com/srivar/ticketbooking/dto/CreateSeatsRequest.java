package com.srivar.ticketbooking.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CreateSeatsRequest(
    @NotEmpty(message = "At least one seat must be provided")
    @Valid
    List<SeatItem> seats
) {
    public record SeatItem(
        @NotBlank(message = "Seat number is required")
        @Size(max = 20, message = "Seat number must be at most 20 characters")
        String seatNumber,

        @NotNull(message = "Seat price is required")
        @DecimalMin(value = "0.01", message = "Seat price must be greater than 0")
        BigDecimal price
    ) {
    }
}
