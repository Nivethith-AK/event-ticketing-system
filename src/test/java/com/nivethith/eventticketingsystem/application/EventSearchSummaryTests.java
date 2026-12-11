package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.storage.EventStore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventSearchSummaryTests {

    private EventStore eventStore;
    private EventManagement eventManagement;
    private VenueManagement venueManagement;

    private List<Event> events;

    @BeforeEach
    void setUp() {

        eventStore = mock(EventStore.class);
        venueManagement = mock(VenueManagement.class);

        eventManagement = new EventManagement(
                eventStore,
                venueManagement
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

        EventSummary summary =
                eventManagement.getEventSummary();

        assertEquals(3, summary.totalEvents());
        assertEquals(2, summary.totalVenues());
    }
}
