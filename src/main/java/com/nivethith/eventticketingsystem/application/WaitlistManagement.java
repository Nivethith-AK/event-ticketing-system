package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class WaitlistManagement {

    private final EventStore eventStore;
    private final AttendeeStore attendeeStore;
    private final TicketStore ticketStore;
    private final WaitlistStore waitlistStore;

    public WaitlistManagement(
            EventStore eventStore,
            AttendeeStore attendeeStore,
            TicketStore ticketStore,
            WaitlistStore waitlistStore) {

        this.eventStore = eventStore;
        this.attendeeStore = attendeeStore;
        this.ticketStore = ticketStore;
        this.waitlistStore = waitlistStore;
    }

    public WaitlistEntry joinWaitlist(Long eventId, Long attendeeId) {

        Event event = eventStore.findById(eventId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Event not found with ID: " + eventId));

        Attendee attendee = attendeeStore.findById(attendeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Attendee not found with ID: " + attendeeId));

        if (event.getVenue() == null) {
            throw new BusinessRuleViolationException(
                    "The event does not have an assigned venue.");
        }

        int capacity = event.getVenue().getCapacity();

        if (capacity <= 0) {
            throw new BusinessRuleViolationException(
                    "The event venue has an invalid capacity.");
        }

        long soldTickets = ticketStore.findByEventId(eventId).size();

        if (soldTickets < capacity) {
            throw new BusinessRuleViolationException(
                    "The event is not sold out. Tickets are still available.");
        }

        boolean alreadyJoined = waitlistStore.findByEventId(eventId)
                .stream()
                .anyMatch(entry ->
                        entry.getAttendee().getId().equals(attendeeId));

        if (alreadyJoined) {
            throw new BusinessRuleViolationException(
                    "This attendee has already joined the event waitlist.");
        }

        WaitlistEntry entry = new WaitlistEntry();
        entry.setEvent(event);
        entry.setAttendee(attendee);
        entry.setRequestedAt(LocalDateTime.now());

        return waitlistStore.save(entry);
    }
}