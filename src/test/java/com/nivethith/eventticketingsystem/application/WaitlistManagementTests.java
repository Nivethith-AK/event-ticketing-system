package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.*;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.*;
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

class WaitlistManagementTests {

    private static final LocalDateTime FIXED_NOW =
            LocalDateTime.of(2026, 12, 11, 10, 0);
    private static final Clock CLOCK = Clock.fixed(
            Instant.parse("2026-12-11T10:00:00Z"),
            ZoneOffset.UTC
    );

    private EventStore eventStore;
    private AttendeeStore attendeeStore;
    private TicketStore ticketStore;
    private WaitlistStore waitlistStore;

    private WaitlistManagement waitlistManagement;

    private Event event;
    private Attendee attendee;

    @BeforeEach
    void setUp() {

        eventStore = mock(EventStore.class);
        attendeeStore = mock(AttendeeStore.class);
        ticketStore = mock(TicketStore.class);
        waitlistStore = mock(WaitlistStore.class);

        waitlistManagement = new WaitlistManagement(
                eventStore,
                attendeeStore,
                ticketStore,
                waitlistStore,
                CLOCK
        );

        Venue venue = new Venue(1L, "Main Hall", "Colombo", 2);

        event = new Event(
                1L,
                "Music Festival",
                "Live music event",
                FIXED_NOW.plusDays(10),
                venue
        );

        attendee = new Attendee(
                1L,
                "Test Attendee",
                "test@example.com"
        );

        when(eventStore.findById(1L)).thenReturn(Optional.of(event));
        when(attendeeStore.findById(1L)).thenReturn(Optional.of(attendee));
    }

    @Test
    void shouldAllowAttendeeToJoinWhenEventIsSoldOut() {

        when(ticketStore.findByEventId(1L))
                .thenReturn(List.of(mock(Ticket.class), mock(Ticket.class)));

        when(waitlistStore.findByEventId(1L))
                .thenReturn(List.of());

        when(waitlistStore.save(any(WaitlistEntry.class)))
                .thenAnswer(invocation -> {
                    WaitlistEntry entry = invocation.getArgument(0);
                    entry.setId(1L);
                    return entry;
                });

        WaitlistEntry result =
                waitlistManagement.joinWaitlist(1L, 1L);

        assertNotNull(result);
        assertEquals(1L, result.getId());
        assertEquals(1L, result.getEvent().getId());
        assertEquals(1L, result.getAttendee().getId());
        assertEquals(FIXED_NOW, result.getRequestedAt());

        verify(waitlistStore).save(any(WaitlistEntry.class));
    }

    @Test
    void shouldRejectWaitlistWhenTicketsAreStillAvailable() {

        when(ticketStore.findByEventId(1L))
                .thenReturn(List.of(mock(Ticket.class)));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> waitlistManagement.joinWaitlist(1L, 1L)
        );

        verify(waitlistStore, never()).save(any(WaitlistEntry.class));
    }

    @Test
    void shouldRejectDuplicateWaitlistEntry() {

        WaitlistEntry existingEntry = new WaitlistEntry(
                1L,
                event,
                attendee,
                LocalDateTime.now()
        );

        when(ticketStore.findByEventId(1L))
                .thenReturn(List.of(mock(Ticket.class), mock(Ticket.class)));

        when(waitlistStore.findByEventId(1L))
                .thenReturn(List.of(existingEntry));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> waitlistManagement.joinWaitlist(1L, 1L)
        );

        verify(waitlistStore, never()).save(any(WaitlistEntry.class));
    }

    @Test
    void shouldNotCreateDuplicateEntriesWhenJoinsAreConcurrent() throws Exception {
        InMemoryEventStore concurrentEventStore = new InMemoryEventStore();
        InMemoryAttendeeStore concurrentAttendeeStore =
                new InMemoryAttendeeStore();
        InMemoryTicketStore concurrentTicketStore = new InMemoryTicketStore();
        InMemoryWaitlistStore concurrentWaitlistStore =
                new InMemoryWaitlistStore();

        Venue fullVenue = new Venue(1L, "Full Hall", "Colombo", 1);
        Event soldOutEvent = concurrentEventStore.save(
                new Event(null, "Sold Out Event", "Waitlist test",
                        LocalDateTime.now().plusDays(1), fullVenue)
        );
        Attendee savedAttendee = concurrentAttendeeStore.save(
                new Attendee(null, "Test Attendee", "test@example.com")
        );
        concurrentTicketStore.save(
                new StandardTicket(null, soldOutEvent, savedAttendee, 100, null)
        );

        WaitlistManagement concurrentManagement = new WaitlistManagement(
                concurrentEventStore,
                concurrentAttendeeStore,
                concurrentTicketStore,
                concurrentWaitlistStore,
                CLOCK
        );

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            Future<Boolean> first = executor.submit(() -> tryJoin(
                    concurrentManagement, soldOutEvent.getId(),
                    savedAttendee.getId(), ready, start));
            Future<Boolean> second = executor.submit(() -> tryJoin(
                    concurrentManagement, soldOutEvent.getId(),
                    savedAttendee.getId(), ready, start));

            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();

            assertEquals(1, (first.get(5, TimeUnit.SECONDS) ? 1 : 0) +
                    (second.get(5, TimeUnit.SECONDS) ? 1 : 0));
            assertEquals(1, concurrentWaitlistStore
                    .findByEventId(soldOutEvent.getId()).size());
        } finally {
            executor.shutdownNow();
        }
    }

    private boolean tryJoin(
            WaitlistManagement concurrentManagement,
            Long eventId,
            Long attendeeId,
            CountDownLatch ready,
            CountDownLatch start) throws InterruptedException {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Concurrent waitlist test timed out.");
        }

        try {
            concurrentManagement.joinWaitlist(eventId, attendeeId);
            return true;
        } catch (BusinessRuleViolationException exception) {
            return false;
        }
    }

    @Test
    void shouldRejectWaitlistForPastEvent() {
        event.setEventDate(FIXED_NOW.minusDays(1));
        when(ticketStore.findByEventId(1L))
                .thenReturn(List.of(mock(Ticket.class), mock(Ticket.class)));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> waitlistManagement.joinWaitlist(1L, 1L)
        );

        verify(waitlistStore, never()).save(any());
    }

    @Test
    void shouldReturnWaitlistInFifoOrderByRequestedAt() {
        Attendee secondAttendee = new Attendee(2L, "Second", "second@example.com");
        WaitlistEntry laterEntry = new WaitlistEntry(
                10L, event, attendee, FIXED_NOW.plusMinutes(5));
        WaitlistEntry earlierEntry = new WaitlistEntry(
                11L, event, secondAttendee, FIXED_NOW.plusMinutes(1));

        when(waitlistStore.findByEventId(1L))
                .thenReturn(List.of(laterEntry, earlierEntry));

        List<WaitlistEntry> ordered = waitlistManagement.findWaitlistByEvent(1L);

        assertEquals(2, ordered.size());
        assertEquals(11L, ordered.get(0).getId());
        assertEquals(10L, ordered.get(1).getId());
    }

    @Test
    void shouldThrowWhenRemovingMissingWaitlistEntry() {
        when(waitlistStore.deleteById(99L)).thenReturn(false);

        assertThrows(
                ResourceNotFoundException.class,
                () -> waitlistManagement.removeWaitlistEntry(99L)
        );
    }
}