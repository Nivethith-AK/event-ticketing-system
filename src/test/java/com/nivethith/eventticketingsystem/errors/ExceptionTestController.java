package com.nivethith.eventticketingsystem.errors;

import com.nivethith.eventticketingsystem.domain.Attendee;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExceptionTestController {

    @GetMapping("/test/not-found")
    public void triggerNotFound() {
        throw new ResourceNotFoundException("Test resource not found.");
    }

    @GetMapping("/test/invalid-request")
    public void triggerInvalidRequest() {
        throw new InvalidRequestException("Test request is invalid.");
    }

    @GetMapping("/test/business-conflict")
    public void triggerBusinessConflict() {
        throw new BusinessRuleViolationException("Test business rule violation.");
    }

    @GetMapping("/test/required-parameter")
    public void requireParameter(@RequestParam Long id) {
    }

    @PostMapping("/test/malformed-json")
    public void requireAttendee(@RequestBody Attendee attendee) {
    }
}
