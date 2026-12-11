package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.*;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.storage.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WaitlistManagementTests {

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
                waitlistStore
        );

        Venue venue = new Venue(1L, "Main Hall", "Colombo", 2);

        event = new Event(
                1L,
                "Music Festival",
                "Live music event",
                LocalDateTime.now().plusDays(10),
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
}