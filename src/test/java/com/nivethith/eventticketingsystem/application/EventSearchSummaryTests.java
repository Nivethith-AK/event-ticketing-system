package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventSearchSummaryTests {

    private EventStore eventStore;
    private EventManagement eventManagement;
    private VenueManagement venueManagement;
    private TicketStore ticketStore;
    private WaitlistStore waitlistStore;

    private List<Event> events;

    @BeforeEach
    void setUp() {

        eventStore = mock(EventStore.class);
        venueManagement = mock(VenueManagement.class);
        ticketStore = mock(TicketStore.class);
        waitlistStore = mock(WaitlistStore.class);

        Clock clock = Clock.fixed(
                Instant.parse("2026-12-11T10:00:00Z"),
                ZoneOffset.UTC
        );

        eventManagement = new EventManagement(
                eventStore,
                venueManagement,
                ticketStore,
                waitlistStore,
                clock
        );

        Venue venue1 = new Venue(1L, "Main Hall", "Colombo", 500);
        Venue venue2 = new Venue(2L, "City Arena", "Kandy", 1000);

        events = List.of(
                new Event(1L, "Technology Summit", "Tech event",
                        LocalDateTime.of(2027, 5, 20, 10, 0), venue1),

                new Event(2L, "Music Festival", "Music event",
                        LocalDateTime.of(2027, 6, 20, 10, 0), venue2),

                new Event(3L, "Technology Workshop", "Workshop",
                        LocalDateTime.of(2027, 7, 20, 10, 0), venue1)
        );
    }

    @Test
    void shouldSearchEventsByName() {

        when(eventStore.findAll()).thenReturn(events);

        List<Event> result =
                eventManagement.searchEvents("technology");

        assertEquals(2, result.size());
        assertTrue(result.stream()
                .allMatch(event ->
                        event.getName().toLowerCase().contains("technology")));
    }

    @Test
    void shouldRejectBlankSearchQuery() {

        assertThrows(
                InvalidRequestException.class,
                () -> eventManagement.searchEvents(" ")
        );

        verify(eventStore, never()).findAll();
    }

    @Test
    void shouldReturnCorrectEventSummary() {

        when(eventStore.findAll()).thenReturn(events);
        when(ticketStore.findByEventId(1L))
                .thenReturn(List.of(new StandardTicket(), new StandardTicket()));
        when(ticketStore.findByEventId(2L)).thenReturn(List.of(new StandardTicket()));
        when(ticketStore.findByEventId(3L)).thenReturn(List.of());

        EventSummary summary =
                eventManagement.getEventSummary();

        assertEquals(3, summary.totalEvents());
        assertEquals(2, summary.totalVenues());
        assertEquals(2000, summary.totalCapacity());
        assertEquals(3, summary.totalTicketsSold());
        assertEquals(1997, summary.availableTickets());
    }
}
