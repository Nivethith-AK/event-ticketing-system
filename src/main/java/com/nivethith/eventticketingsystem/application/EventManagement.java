
package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
public class EventManagement {

    private final EventStore eventStore;
    private final VenueManagement venueManagement;

    public EventManagement(
            EventStore eventStore,
            VenueManagement venueManagement
    ) {
        this.eventStore = eventStore;
        this.venueManagement = venueManagement;
    }

    public Event createEvent(Event event, Long venueId) {

        validateEvent(event);

        Venue venue = venueManagement.findVenueById(venueId);

        event.setId(null);
        event.setVenue(venue);

        return eventStore.save(event);
    }

    public Event updateEvent(
            Long id,
            Event updatedEvent,
            Long venueId
    ) {

        findEventById(id);
        validateEvent(updatedEvent);

        Venue venue = venueManagement.findVenueById(venueId);

        updatedEvent.setId(id);
        updatedEvent.setVenue(venue);

        return eventStore.save(updatedEvent);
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

        List<Event> events = eventStore.findAll();

        long totalVenues = events.stream()
                .map(Event::getVenue)
                .filter(Objects::nonNull)
                .map(Venue::getId)
                .filter(Objects::nonNull)
                .distinct()
                .count();

        return new EventSummary(events.size(), totalVenues);
    }

    public void deleteEvent(Long id) {

        if (!eventStore.deleteById(id)) {
            throw new ResourceNotFoundException(
                    "Event not found with ID: " + id
            );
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
    }
}
