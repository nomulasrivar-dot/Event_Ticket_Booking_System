package com.srivar.ticketbooking.service;

import com.srivar.ticketbooking.dto.CreateEventRequest;
import com.srivar.ticketbooking.dto.CreateSeatsRequest;
import com.srivar.ticketbooking.dto.EventResponse;
import com.srivar.ticketbooking.dto.SeatResponse;
import com.srivar.ticketbooking.entity.Event;
import com.srivar.ticketbooking.entity.Seat;
import com.srivar.ticketbooking.exception.ResourceNotFoundException;
import com.srivar.ticketbooking.repository.EventRepository;
import com.srivar.ticketbooking.repository.SeatRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class EventService {

    private final EventRepository eventRepository;
    private final SeatRepository seatRepository;

    public EventService(EventRepository eventRepository, SeatRepository seatRepository) {
        this.eventRepository = eventRepository;
        this.seatRepository = seatRepository;
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listEvents() {
        return eventRepository.findAllByOrderByEventDateAsc()
            .stream()
            .map(EventResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<SeatResponse> listSeats(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event not found with id: " + eventId);
        }
        return seatRepository.findByEventIdOrderBySeatNumberAsc(eventId)
            .stream()
            .map(SeatResponse::from)
            .toList();
    }

    @Transactional
    public EventResponse createEvent(CreateEventRequest request) {
        Event event = new Event(
            request.name().trim(),
            request.venue().trim(),
            request.eventDate()
        );
        return EventResponse.from(eventRepository.save(event));
    }

    @Transactional
    public List<SeatResponse> addSeats(Long eventId, CreateSeatsRequest request) {
        Event event = eventRepository.findById(eventId)
            .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));

        Set<String> seenNumbers = new HashSet<>();
        List<Seat> seatsToSave = new ArrayList<>();

        for (CreateSeatsRequest.SeatItem item : request.seats()) {
            String seatNumber = item.seatNumber().trim().toUpperCase();
            if (!seenNumbers.add(seatNumber)) {
                throw new IllegalArgumentException("Duplicate seat number in request: " + seatNumber);
            }
            if (seatRepository.existsByEventIdAndSeatNumber(eventId, seatNumber)) {
                throw new IllegalStateException("Seat " + seatNumber + " already exists for event " + eventId);
            }
            seatsToSave.add(new Seat(event, seatNumber, item.price()));
        }

        return seatRepository.saveAll(seatsToSave)
            .stream()
            .map(SeatResponse::from)
            .toList();
    }
}
