package com.srivar.ticketbooking.controller;

import com.srivar.ticketbooking.dto.CreateEventRequest;
import com.srivar.ticketbooking.dto.CreateSeatsRequest;
import com.srivar.ticketbooking.dto.EventResponse;
import com.srivar.ticketbooking.dto.SeatResponse;
import com.srivar.ticketbooking.service.EventService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;

    public EventController(EventService eventService) {
        this.eventService = eventService;
    }

    @GetMapping
    public ResponseEntity<List<EventResponse>> listEvents() {
        return ResponseEntity.ok(eventService.listEvents());
    }

    @GetMapping("/{id}/seats")
    public ResponseEntity<List<SeatResponse>> listSeats(@PathVariable Long id) {
        return ResponseEntity.ok(eventService.listSeats(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<EventResponse> createEvent(@Valid @RequestBody CreateEventRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.createEvent(request));
    }

    @PostMapping("/{id}/seats")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<SeatResponse>> addSeats(
        @PathVariable Long id,
        @Valid @RequestBody CreateSeatsRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(eventService.addSeats(id, request));
    }
}
