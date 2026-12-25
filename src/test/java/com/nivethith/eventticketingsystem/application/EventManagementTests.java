package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryAttendeeStore;
import com.nivethith.eventticketingsystem.storage.InMemoryEventStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryVenueStore;
import com.nivethith.eventticketingsystem.storage.InMemoryWaitlistStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.VenueStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventManagementTests {

    private static final LocalDateTime FIXED_NOW =
            LocalDateTime.of(2026, 12, 11, 10, 0);
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T10:00:00Z"),
            ZoneOffset.UTC
    );

    private EventStore eventStore;
    private VenueManagement venueManagement;
    private TicketStore ticketStore;
    private WaitlistStore waitlistStore;
    private EventManagement eventManagement;

    private Event event;
    private Venue venue;

    private final Long EVENT_ID = 1L;
    private final Long VENUE_ID = 1L;

    @BeforeEach
    void setUp() {
        eventStore = mock(EventStore.class);
        venueManagement = mock(VenueManagement.class);
        ticketStore = mock(TicketStore.class);
        waitlistStore = mock(WaitlistStore.class);

        eventManagement = new EventManagement(
                eventStore,
                venueManagement,
                ticketStore,
                waitlistStore,
                CLOCK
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

    @Test
    void shouldRejectEventWithPastDate() {
        Event pastEvent = new Event(
                null,
                "Past Event",
                "Already happened",
                FIXED_NOW.minusDays(1),
                null
        );

        assertThrows(
                BusinessRuleViolationException.class,
                () -> eventManagement.createEvent(pastEvent, VENUE_ID)
        );

        verifyNoInteractions(venueManagement, eventStore);
    }

    @Test
    void shouldRejectUpdateWhenNewVenueCapacityIsLessThanSoldTickets() {
        Event existing = new Event(
                EVENT_ID,
                "Tech Summit",
                "Conference",
                FIXED_NOW.plusDays(10),
                new Venue(1L, "Big Hall", "Colombo", 100)
        );
        Event updated = new Event(
                null,
                "Tech Summit",
                "Conference",
                FIXED_NOW.plusDays(10),
                null
        );
        Venue smallerVenue = new Venue(2L, "Small Room", "Colombo", 1);

        when(eventStore.findById(EVENT_ID)).thenReturn(Optional.of(existing));
        when(venueManagement.findVenueById(2L)).thenReturn(smallerVenue);
        when(ticketStore.findByEventId(EVENT_ID))
                .thenReturn(List.of(new StandardTicket(), new StandardTicket()));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> eventManagement.updateEvent(EVENT_ID, updated, 2L)
        );

        verify(eventStore, never()).save(any());
    }

    @Test
    void shouldRejectDeletingEventWithActiveTickets() {
        when(eventStore.findById(EVENT_ID)).thenReturn(Optional.of(event));
        when(ticketStore.findByEventId(EVENT_ID))
                .thenReturn(List.of(new StandardTicket()));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> eventManagement.deleteEvent(EVENT_ID)
        );

        verify(eventStore, never()).deleteById(any());
    }

    @Test
    void shouldCoordinateDeleteEventAndTicketPurchaseConcurrently()
            throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 10; attempt++) {
                VenueStore localVenueStore = new InMemoryVenueStore();
                EventStore localEventStore = new InMemoryEventStore();
                TicketStore localTicketStore = new InMemoryTicketStore();
                AttendeeStore localAttendeeStore = new InMemoryAttendeeStore();
                WaitlistStore localWaitlistStore = new InMemoryWaitlistStore();

                VenueManagement localVenueMgmt = new VenueManagement(
                        localVenueStore, localEventStore, localTicketStore);
                EventManagement localEventMgmt = new EventManagement(
                        localEventStore, localVenueMgmt, localTicketStore,
                        localWaitlistStore, CLOCK);
                TicketPurchaseManagement localTicketMgmt = new TicketPurchaseManagement(
                        localTicketStore, localEventStore, localAttendeeStore,
                        ticket -> ticket.calculatePrice(), CLOCK, localWaitlistStore);

                Venue venue = localVenueMgmt.createVenue(
                        new Venue(null, "Hall", "Colombo", 10));
                Event createdEvent = localEventMgmt.createEvent(
                        new Event(null, "Concert", "Music",
                                FIXED_NOW.plusDays(15), null),
                        venue.getId());
                Attendee attendee = localAttendeeStore.save(
                        new Attendee(null, "Buyer", "buyer@example.com"));

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<Boolean> purchase = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localTicketMgmt.purchaseTicket(
                                createdEvent.getId(), attendee.getId(),
                                new StandardTicket(null, null, null, 1000, null));
                        return true;
                    } catch (ResourceNotFoundException ex) {
                        return false;
                    }
                });

                Future<Boolean> deleteEvent = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localEventMgmt.deleteEvent(createdEvent.getId());
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();

                boolean bought = purchase.get(5, TimeUnit.SECONDS);
                boolean deleted = deleteEvent.get(5, TimeUnit.SECONDS);

                assertEquals(1, (bought ? 1 : 0) + (deleted ? 1 : 0));
                if (bought) {
                    assertTrue(localEventStore.findById(createdEvent.getId()).isPresent());
                } else {
                    assertTrue(localTicketStore.findByEventId(createdEvent.getId()).isEmpty());
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
