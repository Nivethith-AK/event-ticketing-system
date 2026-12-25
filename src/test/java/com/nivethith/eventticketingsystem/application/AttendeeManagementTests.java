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
import com.nivethith.eventticketingsystem.storage.InMemoryWaitlistStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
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

class AttendeeManagementTests {

    private AttendeeStore attendeeStore;
    private TicketStore ticketStore;
    private WaitlistStore waitlistStore;
    private AttendeeManagement attendeeManagement;

    @BeforeEach
    void setUp() {
        attendeeStore = new InMemoryAttendeeStore();
        ticketStore = new InMemoryTicketStore();
        waitlistStore = new InMemoryWaitlistStore();
        attendeeManagement = new AttendeeManagement(
                attendeeStore, ticketStore, waitlistStore);
    }

    @Test
    void shouldRegisterAttendeeAndResetId() {
        Attendee saved = attendeeManagement.registerAttendee(
                new Attendee(42L, "Amaya Silva", "amaya@example.com"));

        assertEquals(1L, saved.getId());
        assertEquals("Amaya Silva", saved.getFullName());
        assertEquals("amaya@example.com", saved.getEmail());
    }

    @Test
    void shouldRejectInvalidAttendeeData() {
        assertThrows(InvalidRequestException.class,
                () -> attendeeManagement.registerAttendee(null));
        assertThrows(InvalidRequestException.class,
                () -> attendeeManagement.registerAttendee(
                        new Attendee(null, " ", "amaya@example.com")));
        assertThrows(InvalidRequestException.class,
                () -> attendeeManagement.registerAttendee(
                        new Attendee(null, "Amaya", "invalid-email")));
        assertThrows(InvalidRequestException.class,
                () -> attendeeManagement.registerAttendee(
                        new Attendee(null, "Amaya", "amaya@invalid")));
    }

    @Test
    void shouldRejectDuplicateEmailIgnoringCase() {
        attendeeManagement.registerAttendee(
                new Attendee(null, "Amaya", "amaya@example.com"));

        assertThrows(BusinessRuleViolationException.class,
                () -> attendeeManagement.registerAttendee(
                        new Attendee(null, "Other", "AMAYA@example.com")));
    }

    @Test
    void shouldUpdateAttendeeSuccessfully() {
        Attendee created = attendeeManagement.registerAttendee(
                new Attendee(null, "Amaya", "amaya@example.com"));

        Attendee updated = attendeeManagement.updateAttendee(
                created.getId(),
                new Attendee(null, "Amaya Updated", "amaya@example.com"));

        assertEquals(created.getId(), updated.getId());
        assertEquals("Amaya Updated", updated.getFullName());
    }

    @Test
    void shouldRejectDeletingAttendeeWithActiveTicket() {
        Attendee created = attendeeManagement.registerAttendee(
                new Attendee(null, "Amaya", "amaya@example.com"));
        ticketStore.save(new StandardTicket(null, null, created, 1000, null));

        assertThrows(BusinessRuleViolationException.class,
                () -> attendeeManagement.deleteAttendee(created.getId()));
    }

    @Test
    void shouldDeleteAttendeeWithoutTicketsAndThrowWhenMissing() {
        Attendee created = attendeeManagement.registerAttendee(
                new Attendee(null, "Amaya", "amaya@example.com"));

        attendeeManagement.deleteAttendee(created.getId());

        assertThrows(ResourceNotFoundException.class,
                () -> attendeeManagement.findAttendeeById(created.getId()));
        assertThrows(ResourceNotFoundException.class,
                () -> attendeeManagement.deleteAttendee(999L));
    }

    @Test
    void shouldPreventDuplicateEmailsWhenRegistrationsAreConcurrent()
            throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 10; attempt++) {
                AttendeeStore localAttendeeStore = new InMemoryAttendeeStore();
                TicketStore localTicketStore = new InMemoryTicketStore();
                WaitlistStore localWaitlistStore = new InMemoryWaitlistStore();
                AttendeeManagement localMgmt = new AttendeeManagement(
                        localAttendeeStore, localTicketStore, localWaitlistStore);

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<Boolean> first = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localMgmt.registerAttendee(
                                new Attendee(null, "User One", "same@example.com"));
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                Future<Boolean> second = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localMgmt.registerAttendee(
                                new Attendee(null, "User Two", "SAME@example.com"));
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();

                assertEquals(1,
                        (first.get(5, TimeUnit.SECONDS) ? 1 : 0)
                                + (second.get(5, TimeUnit.SECONDS) ? 1 : 0));
                assertEquals(1, localAttendeeStore.findAll().size());
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void shouldCoordinateDeleteAttendeeAndTicketPurchaseConcurrently()
            throws Exception {
        Clock fixedClock = Clock.fixed(
                Instant.parse("2026-12-11T10:00:00Z"),
                ZoneOffset.UTC
        );
        LocalDateTime eventDate = LocalDateTime.of(2026, 12, 20, 10, 0);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            for (int attempt = 0; attempt < 10; attempt++) {
                AttendeeStore localAttendeeStore = new InMemoryAttendeeStore();
                EventStore localEventStore = new InMemoryEventStore();
                TicketStore localTicketStore = new InMemoryTicketStore();
                WaitlistStore localWaitlistStore = new InMemoryWaitlistStore();

                AttendeeManagement localAttendeeMgmt = new AttendeeManagement(
                        localAttendeeStore, localTicketStore, localWaitlistStore);
                TicketPurchaseManagement localTicketMgmt = new TicketPurchaseManagement(
                        localTicketStore, localEventStore, localAttendeeStore,
                        ticket -> ticket.calculatePrice(), fixedClock, localWaitlistStore);

                Attendee attendee = localAttendeeMgmt.registerAttendee(
                        new Attendee(null, "Amaya", "amaya@example.com"));
                Event event = localEventStore.save(
                        new Event(null, "Summit", "Tech", eventDate,
                                new Venue(1L, "Hall", "Colombo", 10)));

                CountDownLatch ready = new CountDownLatch(2);
                CountDownLatch start = new CountDownLatch(1);

                Future<Boolean> purchase = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localTicketMgmt.purchaseTicket(event.getId(), attendee.getId(),
                                new StandardTicket(null, null, null, 1000, null));
                        return true;
                    } catch (ResourceNotFoundException ex) {
                        return false;
                    }
                });

                Future<Boolean> deleteAttendee = executor.submit(() -> {
                    ready.countDown();
                    if (!start.await(5, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Timeout");
                    }
                    try {
                        localAttendeeMgmt.deleteAttendee(attendee.getId());
                        return true;
                    } catch (BusinessRuleViolationException ex) {
                        return false;
                    }
                });

                assertTrue(ready.await(5, TimeUnit.SECONDS));
                start.countDown();

                boolean bought = purchase.get(5, TimeUnit.SECONDS);
                boolean deleted = deleteAttendee.get(5, TimeUnit.SECONDS);

                assertEquals(1, (bought ? 1 : 0) + (deleted ? 1 : 0));
                if (bought) {
                    assertTrue(localAttendeeStore.findById(attendee.getId()).isPresent());
                } else {
                    assertTrue(localTicketStore.findAll().isEmpty());
                }
            }
        } finally {
            executor.shutdownNow();
        }
    }
}
