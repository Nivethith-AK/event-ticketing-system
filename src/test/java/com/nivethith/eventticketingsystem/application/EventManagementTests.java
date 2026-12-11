package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.EventStore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventManagementTests {

    private EventStore eventStore;
    private VenueManagement venueManagement;
    private EventManagement eventManagement;

    private Event event;
    private Venue venue;

    private final Long EVENT_ID = 1L;
    private final Long VENUE_ID = 1L;

    @BeforeEach
    void setUp() {
        eventStore = mock(EventStore.class);
        venueManagement = mock(VenueManagement.class);

        eventManagement = new EventManagement(
                eventStore,
                venueManagement
        );

        event = mock(Event.class);
        venue = mock(Venue.class);
    }

    @Test
    void shouldCreateEventSuccessfully() {
        when(event.getName()).thenReturn("Technology Summit");
        when(event.getEventDate())
                .thenReturn(LocalDateTime.of(2027, 5, 20, 10, 0));

        when(venueManagement.findVenueById(VENUE_ID))
                .thenReturn(venue);

        when(eventStore.save(event)).thenReturn(event);

        Event result = eventManagement.createEvent(event, VENUE_ID);

        assertSame(event, result);

        verify(event).setId(null);
        verify(event).setVenue(venue);
        verify(eventStore).save(event);
    }

    @Test
    void shouldRejectNullEvent() {
        assertThrows(
                InvalidRequestException.class,
                () -> eventManagement.createEvent(null, VENUE_ID)
        );

        verifyNoInteractions(venueManagement, eventStore);
    }

    @Test
    void shouldRejectEventWithBlankName() {
        when(event.getName()).thenReturn(" ");

        assertThrows(
                InvalidRequestException.class,
                () -> eventManagement.createEvent(event, VENUE_ID)
        );

        verifyNoInteractions(venueManagement, eventStore);
    }

    @Test
    void shouldThrowExceptionWhenEventDoesNotExist() {
        when(eventStore.findById(EVENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventManagement.findEventById(EVENT_ID)
        );
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistingEvent() {
        when(eventStore.deleteById(EVENT_ID))
                .thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> eventManagement.deleteEvent(EVENT_ID)
        );

        verify(eventStore).deleteById(EVENT_ID);
    }
}
