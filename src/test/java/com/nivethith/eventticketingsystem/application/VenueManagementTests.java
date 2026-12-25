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
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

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

    @Test
    void shouldNeverAllowCapacityReductionAndPurchaseToOversellConcurrently()
            throws Exception {
        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-12-11T10:00:00Z"),
                ZoneOffset.UTC
        );
        LocalDateTime eventDate = LocalDateTime.of(2026, 12, 20, 10, 0);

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
                TicketPurchaseManagement localTicketMgmt = new TicketPurchaseManagement(
                        localTicketStore, localEventStore, localAttendeeStore,
                        ticket -> ticket.calculatePrice(), fixedClock, localWaitlistStore);

                Venue venue = localVenueMgmt.createVenue(
                        new Venue(null, "Hall", "Colombo", 2));
                Event event = localEventStore.save(
                        new Event(null, "Show", "Live", eventDate, venue));
                Attendee attendee = localAttendeeStore.save(
                        new Attendee(null, "Buyer", "buyer@example.com"));
                localTicketMgmt.purchaseTicket(event.getId(), attendee.getId(),
                        new StandardTicket(null, null, null, 1000, null));

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<Boolean> reduceCap = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localVenueMgmt.updateVenue(venue.getId(),
                                new Venue(null, "Hall", "Colombo", 1));
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                Future<Boolean> buySecond = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localTicketMgmt.purchaseTicket(event.getId(), attendee.getId(),
                                new StandardTicket(null, null, null, 1000, null));
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();

                boolean reduced = reduceCap.get(5, TimeUnit.SECONDS);
                boolean purchased = buySecond.get(5, TimeUnit.SECONDS);

                int sold = localTicketStore.findByEventId(event.getId()).size();
                int capacity = localVenueStore.findById(venue.getId())
                        .orElseThrow().getCapacity();

                assertEquals(1, (reduced ? 1 : 0) + (purchased ? 1 : 0));
                assertTrue(sold <= capacity,
                        "Sold tickets (" + sold + ") exceeded capacity (" + capacity + ")");
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldCoordinateCreateEventAndDeleteVenueConcurrently() throws Exception {
        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-12-11T10:00:00Z"),
                ZoneOffset.UTC
        );
        LocalDateTime eventDate = LocalDateTime.of(2026, 12, 20, 10, 0);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 10; attempt++) {
                VenueStore localVenueStore = new InMemoryVenueStore();
                EventStore localEventStore = new InMemoryEventStore();
                TicketStore localTicketStore = new InMemoryTicketStore();
                WaitlistStore localWaitlistStore = new InMemoryWaitlistStore();

                VenueManagement localVenueMgmt = new VenueManagement(
                        localVenueStore, localEventStore, localTicketStore);
                EventManagement localEventMgmt = new EventManagement(
                        localEventStore, localVenueMgmt, localTicketStore,
                        localWaitlistStore, fixedClock);

                Venue venue = localVenueMgmt.createVenue(
                        new Venue(null, "Hall", "Colombo", 50));

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<Boolean> createEvent = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localEventMgmt.createEvent(
                                new Event(null, "Expo", "Tech", eventDate, null),
                                venue.getId());
                        return true;
                    } catch (ResourceNotFoundException ex) {
                        return false;
                    }
                });

                Future<Boolean> deleteVenue = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localVenueMgmt.deleteVenue(venue.getId());
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();

                boolean created = createEvent.get(5, TimeUnit.SECONDS);
                boolean deleted = deleteVenue.get(5, TimeUnit.SECONDS);

                assertEquals(1, (created ? 1 : 0) + (deleted ? 1 : 0));
                if (created) {
                    assertTrue(localVenueStore.findById(venue.getId()).isPresent());
                } else {
                    assertTrue(localEventStore.findAll().isEmpty());
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
