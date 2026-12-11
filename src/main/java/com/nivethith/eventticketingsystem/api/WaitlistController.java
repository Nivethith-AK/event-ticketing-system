package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.WaitlistManagement;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
}