package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import org.springframework.stereotype.Service;

import java.util.List;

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
