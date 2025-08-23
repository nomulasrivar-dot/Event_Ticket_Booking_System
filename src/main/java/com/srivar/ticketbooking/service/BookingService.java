package com.srivar.ticketbooking.service;

import com.srivar.ticketbooking.dto.BookingResponse;
import com.srivar.ticketbooking.entity.Booking;
import com.srivar.ticketbooking.entity.BookingStatus;
import com.srivar.ticketbooking.entity.Seat;
import com.srivar.ticketbooking.entity.SeatStatus;
import com.srivar.ticketbooking.entity.User;
import com.srivar.ticketbooking.exception.ForbiddenActionException;
import com.srivar.ticketbooking.exception.ResourceNotFoundException;
import com.srivar.ticketbooking.exception.SeatAlreadyBookedException;
import com.srivar.ticketbooking.exception.SeatNotFoundException;
import com.srivar.ticketbooking.repository.BookingRepository;
import com.srivar.ticketbooking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class BookingService {

    private final SeatRepository seatRepository;
    private final BookingRepository bookingRepository;

    public BookingService(SeatRepository seatRepository, BookingRepository bookingRepository) {
        this.seatRepository = seatRepository;
        this.bookingRepository = bookingRepository;
    }

    /**
     * Books a single seat atomically using a PESSIMISTIC_WRITE row lock.
     * Concurrent transactions attempting to book the same seat wait until the
     * lock holder commits, then see SeatStatus.BOOKED and fail with 409 Conflict.
     */
    @Transactional
    public Booking book(Long seatId, User user) {
        Seat seat = seatRepository.findForUpdate(seatId)
            .orElseThrow(() -> new SeatNotFoundException(seatId));

        if (seat.getStatus() == SeatStatus.BOOKED) {
            throw new SeatAlreadyBookedException(seatId);
        }

        seat.setStatus(SeatStatus.BOOKED);
        seatRepository.save(seat);
        Booking saved = bookingRepository.save(new Booking(user, seat));
        // Eagerly touch lazy event association while transaction is open to prevent LazyInitializationException.
        saved.getSeat().getEvent().getName();
        return saved;
    }

    @Transactional
    public BookingResponse bookAndRespond(Long seatId, User user) {
        return BookingResponse.from(book(seatId, user));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> getBookingsForUser(Long userId) {
        return bookingRepository.findByUserIdWithDetails(userId)
            .stream()
            .map(BookingResponse::from)
            .toList();
    }

    /**
     * Cancels a booking owned by the caller and releases the seat back to AVAILABLE
     * inside a single transaction while holding a pessimistic lock on the seat row.
     */
    @Transactional
    public BookingResponse cancel(Long bookingId, User user) {
        Booking booking = bookingRepository.findById(bookingId)
            .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + bookingId));

        if (!booking.getUser().getId().equals(user.getId())) {
            throw new ForbiddenActionException("You can only cancel your own bookings.");
        }

        if (booking.getStatus() == BookingStatus.CANCELLED) {
            throw new IllegalStateException("Booking " + bookingId + " is already cancelled.");
        }

        Seat seat = seatRepository.findForUpdate(booking.getSeat().getId())
            .orElseThrow(() -> new SeatNotFoundException(booking.getSeat().getId()));

        booking.setStatus(BookingStatus.CANCELLED);
        seat.setStatus(SeatStatus.AVAILABLE);

        seatRepository.save(seat);
        Booking saved = bookingRepository.save(booking);
        return BookingResponse.from(saved);
    }
}
