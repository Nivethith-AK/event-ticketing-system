
package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryWaitlistStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

@Service
public class EventManagement {

    private final EventStore eventStore;
    private final VenueManagement venueManagement;
    private final TicketStore ticketStore;
    private final WaitlistStore waitlistStore;
    private final Clock clock;

    public EventManagement(
            EventStore eventStore,
            VenueManagement venueManagement
    ) {
        this(eventStore, venueManagement, new InMemoryTicketStore(),
                new InMemoryWaitlistStore(), Clock.systemDefaultZone());
    }

    @Autowired
    public EventManagement(
            EventStore eventStore,
            VenueManagement venueManagement,
            TicketStore ticketStore,
            WaitlistStore waitlistStore,
            Clock clock
    ) {
        this.eventStore = eventStore;
        this.venueManagement = venueManagement;
        this.ticketStore = ticketStore;
        this.waitlistStore = waitlistStore;
        this.clock = clock;
    }

    public Event createEvent(Event event, Long venueId) {

        validateEvent(event);

        synchronized (ticketStore) {
            Venue venue = venueManagement.findVenueById(venueId);

            event.setId(null);
            event.setVenue(venue);

            return eventStore.save(event);
        }
    }

    public Event updateEvent(
            Long id,
            Event updatedEvent,
            Long venueId
    ) {

        validateEvent(updatedEvent);

        synchronized (ticketStore) {
            findEventById(id);

            Venue venue = venueManagement.findVenueById(venueId);

            int soldTickets = ticketStore.findByEventId(id).size();
            if (soldTickets > venue.getCapacity()) {
                throw new BusinessRuleViolationException(
                        "Venue capacity (" + venue.getCapacity()
                                + ") is less than tickets already sold ("
                                + soldTickets + ")."
                );
            }

            updatedEvent.setId(id);
            updatedEvent.setVenue(venue);

            Event saved = eventStore.save(updatedEvent);

            for (Ticket ticket : ticketStore.findByEventId(id)) {
                ticket.setEvent(saved);
                ticketStore.save(ticket);
            }
            for (WaitlistEntry entry : waitlistStore.findByEventId(id)) {
                entry.setEvent(saved);
                waitlistStore.save(entry);
            }

            return saved;
        }
    }

    public Event findEventById(Long id) {

        return eventStore.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Event not found with ID: " + id
                        )
                );
    }

    public List<Event> findAllEvents() {
        return eventStore.findAll();
    }

    public List<Event> searchEvents(String query) {

        if (query == null || query.isBlank()) {
            throw new InvalidRequestException(
                    "A search query is required."
            );
        }

        String searchTerm = query.trim().toLowerCase();

        return eventStore.findAll().stream()
                .filter(event ->
                        event.getName() != null &&
                                event.getName().toLowerCase().contains(searchTerm)
                )
                .toList();
    }

    public EventSummary getEventSummary() {

        synchronized (ticketStore) {
            List<Event> events = eventStore.findAll();

            long totalVenues = events.stream()
                    .map(Event::getVenue)
                    .filter(Objects::nonNull)
                    .map(Venue::getId)
                    .filter(Objects::nonNull)
                    .distinct()
                    .count();

            long totalCapacity = events.stream()
                    .map(Event::getVenue)
                    .filter(Objects::nonNull)
                    .mapToLong(venue -> Math.max(0, venue.getCapacity()))
                    .sum();

            long totalTicketsSold = events.stream()
                    .map(Event::getId)
                    .filter(Objects::nonNull)
                    .mapToLong(eventId -> ticketStore.findByEventId(eventId).size())
                    .sum();

            long availableTickets = Math.max(0L, totalCapacity - totalTicketsSold);

            return new EventSummary(
                    events.size(),
                    totalVenues,
                    totalCapacity,
                    totalTicketsSold,
                    availableTickets
            );
        }
    }

    public void deleteEvent(Long id) {

        synchronized (ticketStore) {
            if (eventStore.findById(id).isPresent()) {
                if (!ticketStore.findByEventId(id).isEmpty()) {
                    throw new BusinessRuleViolationException(
                            "Cannot delete an event that has active tickets."
                    );
                }

                for (WaitlistEntry entry : waitlistStore.findByEventId(id)) {
                    if (entry.getId() != null) {
                        waitlistStore.deleteById(entry.getId());
                    }
                }
            }

            if (!eventStore.deleteById(id)) {
                throw new ResourceNotFoundException(
                        "Event not found with ID: " + id
                );
            }
        }
    }

    private void validateEvent(Event event) {

        if (event == null) {
            throw new InvalidRequestException(
                    "Event information is required."
            );
        }

        if (event.getName() == null ||
                event.getName().isBlank()) {
            throw new InvalidRequestException(
                    "Event name is required."
            );
        }

        if (event.getEventDate() == null) {
            throw new InvalidRequestException(
                    "Event date is required."
            );
        }

        if (event.getEventDate().isBefore(LocalDateTime.now(clock))) {
            throw new BusinessRuleViolationException(
                    "Event date cannot be in the past."
            );
        }
    }
}
