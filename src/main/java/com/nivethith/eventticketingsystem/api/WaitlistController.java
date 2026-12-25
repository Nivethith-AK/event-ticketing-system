package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.WaitlistManagement;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/waitlist")
public class WaitlistController {

    private final WaitlistManagement waitlistManagement;

    public WaitlistController(WaitlistManagement waitlistManagement) {
        this.waitlistManagement = waitlistManagement;
    }

    @Operation(summary = "Join the waitlist for a sold-out event")
    @PostMapping("/events/{eventId}/attendees/{attendeeId}")
    public ResponseEntity<WaitlistEntry> joinWaitlist(
            @PathVariable Long eventId,
            @PathVariable Long attendeeId) {

        WaitlistEntry entry =
                waitlistManagement.joinWaitlist(eventId, attendeeId);

        return ResponseEntity.status(HttpStatus.CREATED).body(entry);
    }

    @Operation(summary = "Get ordered waitlist entries for an event")
    @GetMapping("/events/{eventId}")
    public ResponseEntity<List<WaitlistEntry>> getWaitlistForEvent(
            @PathVariable Long eventId) {

        return ResponseEntity.ok(
                waitlistManagement.findWaitlistByEvent(eventId));
    }

    @Operation(summary = "Remove an entry from the waitlist")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeWaitlistEntry(@PathVariable Long id) {
        waitlistManagement.removeWaitlistEntry(id);
    }
}