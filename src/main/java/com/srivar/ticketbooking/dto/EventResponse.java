package com.srivar.ticketbooking.dto;

import com.srivar.ticketbooking.entity.Event;

import java.time.LocalDateTime;

public record EventResponse(
    Long id,
    String name,
    String venue,
    LocalDateTime eventDate
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
            event.getId(),
            event.getName(),
            event.getVenue(),
            event.getEventDate()
        );
    }
}
