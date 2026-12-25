package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryEventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.VenueStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class VenueManagement {

    private final VenueStore venueStore;
    private final EventStore eventStore;
    private final TicketStore ticketStore;

    public VenueManagement(VenueStore venueStore) {
        this(venueStore, new InMemoryEventStore(), new InMemoryTicketStore());
    }

    @Autowired
    public VenueManagement(
            VenueStore venueStore,
            EventStore eventStore,
            TicketStore ticketStore
    ) {
        this.venueStore = venueStore;
        this.eventStore = eventStore;
        this.ticketStore = ticketStore;
    }

    public Venue createVenue(Venue venue) {

        validateVenue(venue);

        synchronized (ticketStore) {
            venue.setId(null);

            return venueStore.save(venue);
        }
    }

    public Venue updateVenue(Long id, Venue updatedVenue) {

        validateVenue(updatedVenue);

        synchronized (ticketStore) {
            findVenueById(id);

            List<Event> hostedEvents = eventStore.findAll().stream()
                    .filter(event -> event.getVenue() != null
                            && id.equals(event.getVenue().getId()))
                    .toList();

            for (Event event : hostedEvents) {
                if (event.getId() != null) {
                    int soldTickets = ticketStore.findByEventId(event.getId()).size();
                    if (updatedVenue.getCapacity() < soldTickets) {
                        throw new BusinessRuleViolationException(
                                "Venue capacity cannot be less than tickets already sold ("
                                        + soldTickets + ") for event ID: " + event.getId()
                        );
                    }
                }
            }

            updatedVenue.setId(id);
            Venue saved = venueStore.save(updatedVenue);

            for (Event event : hostedEvents) {
                event.setVenue(saved);
                eventStore.save(event);
            }

            return saved;
        }
    }

    public Venue findVenueById(Long id) {

        return venueStore.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Venue not found with ID: " + id
                        )
                );
    }

    public List<Venue> findAllVenues() {
        return venueStore.findAll();
    }

    public void deleteVenue(Long id) {

        synchronized (ticketStore) {
            if (venueStore.findById(id).isPresent()) {
                boolean hasEvents = eventStore.findAll().stream()
                        .anyMatch(event -> event.getVenue() != null
                                && id.equals(event.getVenue().getId()));

                if (hasEvents) {
                    throw new BusinessRuleViolationException(
                            "Cannot delete a venue that is assigned to existing events."
                    );
                }
            }

            if (!venueStore.deleteById(id)) {
                throw new ResourceNotFoundException(
                        "Venue not found with ID: " + id
                );
            }
        }
    }

    private void validateVenue(Venue venue) {

        if (venue == null) {
            throw new InvalidRequestException(
                    "Venue information is required."
            );
        }

        if (venue.getName() == null ||
                venue.getName().isBlank()) {
            throw new InvalidRequestException(
                    "Venue name is required."
            );
        }

        if (venue.getLocation() == null ||
                venue.getLocation().isBlank()) {
            throw new InvalidRequestException(
                    "Venue location is required."
            );
        }

        if (venue.getCapacity() <= 0) {
            throw new InvalidRequestException(
                    "Venue capacity must be greater than zero."
            );
        }
    }
}
