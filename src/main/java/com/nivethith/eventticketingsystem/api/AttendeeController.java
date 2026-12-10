package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.application.AttendeeManagement;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/attendees")
public class AttendeeController {

    private final AttendeeManagement attendeeManagement;

    public AttendeeController(AttendeeManagement attendeeManagement) {
        this.attendeeManagement = attendeeManagement;
    }

    @Operation(summary = "Get all attendees")
    @GetMapping
    public List<Attendee> getAllAttendees() {
        return attendeeManagement.findAllAttendees();
    }

    @Operation(summary = "Get an attendee by ID")
    @GetMapping("/{id}")
    public Attendee getAttendeeById(@PathVariable Long id) {
        return attendeeManagement.findAttendeeById(id);
    }

    @Operation(summary = "Register a new attendee")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Attendee registerAttendee(@RequestBody Attendee attendee) {
        return attendeeManagement.registerAttendee(attendee);
    }

    @Operation(summary = "Update an existing attendee")
    @PutMapping("/{id}")
    public Attendee updateAttendee(
            @PathVariable Long id,
            @RequestBody Attendee attendee) {
        return attendeeManagement.updateAttendee(id, attendee);
    }

    @Operation(summary = "Delete an attendee")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAttendee(@PathVariable Long id) {
        attendeeManagement.deleteAttendee(id);
    }
}

