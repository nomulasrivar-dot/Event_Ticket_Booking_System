package com.srivar.ticketbooking;

import com.srivar.ticketbooking.entity.Booking;
import com.srivar.ticketbooking.entity.BookingStatus;
import com.srivar.ticketbooking.entity.Event;
import com.srivar.ticketbooking.entity.Role;
import com.srivar.ticketbooking.entity.Seat;
import com.srivar.ticketbooking.entity.SeatStatus;
import com.srivar.ticketbooking.entity.User;
import com.srivar.ticketbooking.exception.ForbiddenActionException;
import com.srivar.ticketbooking.exception.SeatAlreadyBookedException;
import com.srivar.ticketbooking.repository.BookingRepository;
import com.srivar.ticketbooking.repository.EventRepository;
import com.srivar.ticketbooking.repository.SeatRepository;
import com.srivar.ticketbooking.repository.UserRepository;
import com.srivar.ticketbooking.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@ActiveProfiles("test")
class BookingServiceTest {

    @Autowired
    private BookingService bookingService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EventRepository eventRepository;
    @Autowired
    private SeatRepository seatRepository;
    @Autowired
    private BookingRepository bookingRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private User alice;
    private User bob;
    private Seat seat;

    @BeforeEach
    void setUp() {
        alice = userRepository.save(new User("Alice", "alice@example.com", passwordEncoder.encode("secret123"), Role.USER));
        bob = userRepository.save(new User("Bob", "bob@example.com", passwordEncoder.encode("secret123"), Role.USER));
        Event event = eventRepository.save(new Event("Tech Summit", "Bengaluru Hall", LocalDateTime.now().plusDays(15)));
        seat = seatRepository.save(new Seat(event, "A1", new BigDecimal("499.00")));
    }

    @AfterEach
    void tearDown() {
        bookingRepository.deleteAll();
        seatRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void bookFreeSeat_succeedsAndMarksSeatBooked() {
        Booking booking = bookingService.book(seat.getId(), alice);

        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        Seat updated = seatRepository.findById(seat.getId()).orElseThrow();
        assertEquals(SeatStatus.BOOKED, updated.getStatus());
    }

    @Test
    void bookAlreadyBookedSeat_throwsConflict() {
        bookingService.book(seat.getId(), alice);

        assertThrows(SeatAlreadyBookedException.class, () -> bookingService.book(seat.getId(), bob));
    }

    @Test
    void cancelAnotherUsersBooking_throwsForbidden() {
        Booking booking = bookingService.book(seat.getId(), alice);

        assertThrows(ForbiddenActionException.class, () -> bookingService.cancel(booking.getId(), bob));
        assertEquals(BookingStatus.CONFIRMED, bookingRepository.findById(booking.getId()).orElseThrow().getStatus());
    }

    @Test
    void cancelOwnBooking_releasesSeatForRebooking() {
        Booking booking = bookingService.book(seat.getId(), alice);
        bookingService.cancel(booking.getId(), alice);

        assertEquals(BookingStatus.CANCELLED, bookingRepository.findById(booking.getId()).orElseThrow().getStatus());
        assertEquals(SeatStatus.AVAILABLE, seatRepository.findById(seat.getId()).orElseThrow().getStatus());

        Booking rebooked = bookingService.book(seat.getId(), bob);
        assertEquals(BookingStatus.CONFIRMED, rebooked.getStatus());
    }
}
