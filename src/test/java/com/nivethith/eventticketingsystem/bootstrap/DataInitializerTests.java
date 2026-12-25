package com.nivethith.eventticketingsystem.bootstrap;

import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.storage.InMemoryAttendeeStore;
import com.nivethith.eventticketingsystem.storage.InMemoryEventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryVenueStore;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class DataInitializerTests {

    private static final Clock FIXED_CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T10:00:00Z"),
            ZoneOffset.UTC
    );

    @Test
    void shouldSeedFiveRecordsPerEntityWithValidRelationships() {
        InMemoryVenueStore venueStore = new InMemoryVenueStore();
        InMemoryAttendeeStore attendeeStore = new InMemoryAttendeeStore();
        InMemoryEventStore eventStore = new InMemoryEventStore();
        InMemoryTicketStore ticketStore = new InMemoryTicketStore();

        DataInitializer initializer = new DataInitializer(
                venueStore, attendeeStore, eventStore, ticketStore, FIXED_CLOCK);

        initializer.run();

        assertEquals(5, venueStore.findAll().size());
        assertEquals(5, attendeeStore.findAll().size());
        assertEquals(5, eventStore.findAll().size());
        assertEquals(5, ticketStore.findAll().size());

        LocalDateTime now = LocalDateTime.now(FIXED_CLOCK);
        assertTrue(eventStore.findAll().stream()
                .allMatch(event -> event.getVenue() != null
                        && event.getEventDate().isAfter(now)));

        for (Ticket ticket : ticketStore.findAll()) {
            assertNotNull(ticket.getEvent());
            assertNotNull(ticket.getAttendee());
            assertTrue(ticket.getBasePrice() > 0);
        }
    }

    @Test
    void shouldNotDuplicateRecordsWhenRunTwice() {
        InMemoryVenueStore venueStore = new InMemoryVenueStore();
        InMemoryAttendeeStore attendeeStore = new InMemoryAttendeeStore();
        InMemoryEventStore eventStore = new InMemoryEventStore();
        InMemoryTicketStore ticketStore = new InMemoryTicketStore();

        DataInitializer initializer = new DataInitializer(
                venueStore, attendeeStore, eventStore, ticketStore, FIXED_CLOCK);

        initializer.run();
        initializer.run();

        assertEquals(5, venueStore.findAll().size());
        assertEquals(5, attendeeStore.findAll().size());
        assertEquals(5, eventStore.findAll().size());
        assertEquals(5, ticketStore.findAll().size());
    }
}
