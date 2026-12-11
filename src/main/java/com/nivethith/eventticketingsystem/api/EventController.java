package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.EventManagement;
import com.nivethith.eventticketingsystem.application.EventSummary;
import com.nivethith.eventticketingsystem.domain.Event;

import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventManagement eventManagement;

    public EventController(EventManagement eventManagement) {
        this.eventManagement = eventManagement;
    }

    @Operation(summary = "Create a new event")
    @PostMapping
    public ResponseEntity<Event> createEvent(
            @RequestBody Event event,
            @RequestParam Long venueId
    ) {
        Event createdEvent =
                eventManagement.createEvent(event, venueId);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(createdEvent);
    }

    @Operation(summary = "Get all events")
    @GetMapping
    public ResponseEntity<List<Event>> getAllEvents() {

        return ResponseEntity.ok(
                eventManagement.findAllEvents()
        );
    }

    @Operation(summary = "Search events by name")
    @GetMapping("/search")
    public ResponseEntity<List<Event>> searchEvents(
            @RequestParam String query
    ) {
        return ResponseEntity.ok(
                eventManagement.searchEvents(query)
        );
    }

    @Operation(summary = "Get event summary statistics")
    @GetMapping("/summary")
    public ResponseEntity<EventSummary> getEventSummary() {

        return ResponseEntity.ok(
                eventManagement.getEventSummary()
        );
    }

    @Operation(summary = "Get an event by ID")
    @GetMapping("/{id}")
    public ResponseEntity<Event> getEventById(
            @PathVariable Long id
    ) {
        return ResponseEntity.ok(
                eventManagement.findEventById(id)
        );
    }

    @Operation(summary = "Update an existing event")
    @PutMapping("/{id}")
    public ResponseEntity<Event> updateEvent(
            @PathVariable Long id,
            @RequestBody Event event,
            @RequestParam Long venueId
    ) {
        Event updatedEvent =
                eventManagement.updateEvent(id, event, venueId);

        return ResponseEntity.ok(updatedEvent);
    }

    @Operation(summary = "Delete an event")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteEvent(
            @PathVariable Long id
    ) {
        eventManagement.deleteEvent(id);

        return ResponseEntity.noContent().build();
    }
}
