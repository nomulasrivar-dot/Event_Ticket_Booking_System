package com.srivar.ticketbooking.controller;

import com.srivar.ticketbooking.dto.BookingResponse;
import com.srivar.ticketbooking.dto.CreateBookingRequest;
import com.srivar.ticketbooking.entity.Booking;
import com.srivar.ticketbooking.security.CustomUserDetails;
import com.srivar.ticketbooking.service.BookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    public ResponseEntity<BookingResponse> bookSeat(
        @Valid @RequestBody CreateBookingRequest request,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {
        Booking booking = bookingService.book(request.seatId(), principal.getUser());
        return ResponseEntity.status(HttpStatus.CREATED).body(BookingResponse.from(booking));
    }

    @GetMapping("/me")
    public ResponseEntity<List<BookingResponse>> getMyBookings(
        @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(bookingService.getBookingsForUser(principal.getUser().getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<BookingResponse> cancelBooking(
        @PathVariable Long id,
        @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(bookingService.cancel(id, principal.getUser()));
    }
}
