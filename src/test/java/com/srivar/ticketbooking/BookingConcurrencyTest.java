package com.srivar.ticketbooking;

import com.srivar.ticketbooking.entity.BookingStatus;
import com.srivar.ticketbooking.entity.Event;
import com.srivar.ticketbooking.entity.Role;
import com.srivar.ticketbooking.entity.Seat;
import com.srivar.ticketbooking.entity.SeatStatus;
import com.srivar.ticketbooking.entity.User;
import com.srivar.ticketbooking.exception.SeatAlreadyBookedException;
import com.srivar.ticketbooking.repository.BookingRepository;
import com.srivar.ticketbooking.repository.EventRepository;
import com.srivar.ticketbooking.repository.SeatRepository;
import com.srivar.ticketbooking.repository.UserRepository;
import com.srivar.ticketbooking.service.BookingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verifies pessimistic row locking prevents double booking under contention.
 * Fires 10 simultaneous booking threads for the exact same seat and asserts
 * that exactly 1 succeeds while the remaining 9 fail with SeatAlreadyBookedException.
 */
@SpringBootTest
@ActiveProfiles("test")
class BookingConcurrencyTest {

    private static final int THREAD_COUNT = 10;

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

    @AfterEach
    void tearDown() {
        bookingRepository.deleteAll();
        seatRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void tenParallelRequestsForOneSeat_yieldsExactlyOneConfirmedBooking() throws Exception {
        Event event = eventRepository.save(
            new Event("Final Concert", "Main Stadium", LocalDateTime.now().plusDays(30))
        );
        Seat seat = seatRepository.save(new Seat(event, "VIP-1", new BigDecimal("1999.00")));

        List<User> users = new ArrayList<>();
        for (int i = 0; i < THREAD_COUNT; i++) {
            users.add(userRepository.save(new User(
                "User " + i,
                "user" + i + "@example.com",
                passwordEncoder.encode("secret123"),
                Role.USER
            )));
        }

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch readyLatch = new CountDownLatch(THREAD_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger alreadyBookedCount = new AtomicInteger(0);
        List<Future<?>> futures = new ArrayList<>();

        for (User user : users) {
            futures.add(executor.submit(() -> {
                readyLatch.countDown();
                try {
                    startLatch.await();
                    bookingService.book(seat.getId(), user);
                    successCount.incrementAndGet();
                } catch (SeatAlreadyBookedException ex) {
                    alreadyBookedCount.incrementAndGet();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }));
        }

        readyLatch.await();
        startLatch.countDown();

        for (Future<?> future : futures) {
            future.get();
        }
        executor.shutdown();

        assertEquals(1, successCount.get(), "Exactly one booking request must succeed");
        assertEquals(THREAD_COUNT - 1, alreadyBookedCount.get(), "Remaining nine requests must fail");
        assertEquals(1L, bookingRepository.countBySeatIdAndStatus(seat.getId(), BookingStatus.CONFIRMED));
        assertEquals(SeatStatus.BOOKED, seatRepository.findById(seat.getId()).orElseThrow().getStatus());
    }
}
