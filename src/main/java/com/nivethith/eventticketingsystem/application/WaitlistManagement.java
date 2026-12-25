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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

@Service
public class WaitlistManagement {

    private static final Comparator<WaitlistEntry> FIFO_ORDER = Comparator
            .comparing(WaitlistEntry::getRequestedAt,
                    Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(WaitlistEntry::getId,
                    Comparator.nullsLast(Comparator.naturalOrder()));

    private final EventStore eventStore;
    private final AttendeeStore attendeeStore;
    private final TicketStore ticketStore;
    private final WaitlistStore waitlistStore;
    private final Clock clock;

    public WaitlistManagement(
            EventStore eventStore,
            AttendeeStore attendeeStore,
            TicketStore ticketStore,
            WaitlistStore waitlistStore) {
        this(eventStore, attendeeStore, ticketStore, waitlistStore,
                Clock.systemDefaultZone());
    }

    @Autowired
    public WaitlistManagement(
            EventStore eventStore,
            AttendeeStore attendeeStore,
            TicketStore ticketStore,
            WaitlistStore waitlistStore,
            Clock clock) {

        this.eventStore = eventStore;
        this.attendeeStore = attendeeStore;
        this.ticketStore = ticketStore;
        this.waitlistStore = waitlistStore;
        this.clock = clock;
    }

    public WaitlistEntry joinWaitlist(Long eventId, Long attendeeId) {

        synchronized (ticketStore) {
            Event event = eventStore.findById(eventId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Event not found with ID: " + eventId));

            Attendee attendee = attendeeStore.findById(attendeeId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Attendee not found with ID: " + attendeeId));

            if (event.getEventDate() != null
                    && event.getEventDate().isBefore(LocalDateTime.now(clock))) {
                throw new BusinessRuleViolationException(
                        "Cannot join the waitlist for a past event.");
            }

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
                    .anyMatch(entry -> entry.getAttendee() != null
                            && attendeeId.equals(entry.getAttendee().getId()));

            if (alreadyJoined) {
                throw new BusinessRuleViolationException(
                        "This attendee has already joined the event waitlist.");
            }

            WaitlistEntry entry = new WaitlistEntry();
            entry.setEvent(event);
            entry.setAttendee(attendee);
            entry.setRequestedAt(LocalDateTime.now(clock));

            return waitlistStore.save(entry);
        }
    }

    public List<WaitlistEntry> findWaitlistByEvent(Long eventId) {
        synchronized (ticketStore) {
            if (eventStore.findById(eventId).isEmpty()) {
                throw new ResourceNotFoundException(
                        "Event not found with ID: " + eventId);
            }

            return waitlistStore.findByEventId(eventId).stream()
                    .sorted(FIFO_ORDER)
                    .toList();
        }
    }

    public void removeWaitlistEntry(Long id) {
        synchronized (ticketStore) {
            if (!waitlistStore.deleteById(id)) {
                throw new ResourceNotFoundException(
                        "Waitlist entry not found with ID: " + id);
            }
        }
    }
}