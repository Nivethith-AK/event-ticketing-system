package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryEventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryVenueStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.VenueStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class VenueManagementTests {

    private VenueStore venueStore;
    private EventStore eventStore;
    private TicketStore ticketStore;
    private VenueManagement venueManagement;

    @BeforeEach
    void setUp() {
        venueStore = new InMemoryVenueStore();
        eventStore = new InMemoryEventStore();
        ticketStore = new InMemoryTicketStore();
        venueManagement = new VenueManagement(venueStore, eventStore, ticketStore);
    }

    @Test
    void shouldCreateVenueAndResetProvidedId() {
        Venue input = new Venue(99L, "Main Auditorium", "Colombo", 500);

        Venue saved = venueManagement.createVenue(input);

        assertEquals(1L, saved.getId());
        assertEquals("Main Auditorium", saved.getName());
        assertEquals("Colombo", saved.getLocation());
        assertEquals(500, saved.getCapacity());
    }

    @Test
    void shouldRejectInvalidVenueFields() {
        assertThrows(InvalidRequestException.class,
                () -> venueManagement.createVenue(null));
        assertThrows(InvalidRequestException.class,
                () -> venueManagement.createVenue(new Venue(null, " ", "Colombo", 10)));
        assertThrows(InvalidRequestException.class,
                () -> venueManagement.createVenue(new Venue(null, "Hall", " ", 10)));
        assertThrows(InvalidRequestException.class,
                () -> venueManagement.createVenue(new Venue(null, "Hall", "Colombo", 0)));
    }

    @Test
    void shouldUpdateVenueAndRefreshEventVenueReference() {
        Venue created = venueManagement.createVenue(
                new Venue(null, "Old Hall", "Colombo", 100));
        Event event = eventStore.save(
                new Event(null, "Conference", "Annual",
                        LocalDateTime.of(2027, 5, 1, 10, 0), created));

        Venue updated = venueManagement.updateVenue(
                created.getId(),
                new Venue(null, "New Hall", "Kandy", 200));

        assertEquals(created.getId(), updated.getId());
        assertEquals("New Hall", updated.getName());
        assertEquals(200, eventStore.findById(event.getId())
                .orElseThrow().getVenue().getCapacity());
    }

    @Test
    void shouldRejectCapacityReductionBelowSoldTickets() {
        Venue created = venueManagement.createVenue(
                new Venue(null, "Hall", "Colombo", 5));
        Event event = eventStore.save(
                new Event(null, "Concert", "Live",
                        LocalDateTime.of(2027, 5, 1, 10, 0), created));
        ticketStore.save(new StandardTicket(null, event, null, 1000, null));
        ticketStore.save(new StandardTicket(null, event, null, 1000, null));

        assertThrows(BusinessRuleViolationException.class,
                () -> venueManagement.updateVenue(
                        created.getId(),
                        new Venue(null, "Hall", "Colombo", 1)));
    }

    @Test
    void shouldRejectDeletingVenueWithAssignedEvents() {
        Venue created = venueManagement.createVenue(
                new Venue(null, "Hall", "Colombo", 100));
        eventStore.save(new Event(null, "Expo", "Tech",
                LocalDateTime.of(2027, 5, 1, 10, 0), created));

        assertThrows(BusinessRuleViolationException.class,
                () -> venueManagement.deleteVenue(created.getId()));
    }

    @Test
    void shouldDeleteUnusedVenueAndThrowWhenNotFound() {
        Venue created = venueManagement.createVenue(
                new Venue(null, "Hall", "Colombo", 100));

        venueManagement.deleteVenue(created.getId());

        assertThrows(ResourceNotFoundException.class,
                () -> venueManagement.findVenueById(created.getId()));
        assertThrows(ResourceNotFoundException.class,
                () -> venueManagement.deleteVenue(999L));
    }
}
