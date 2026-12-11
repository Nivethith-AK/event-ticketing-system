package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.pricing.TicketPricingRule;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TicketPurchaseManagementTests {

    private TicketStore ticketStore;
    private EventStore eventStore;
    private AttendeeStore attendeeStore;
    private TicketPricingRule ticketPricingRule;
    private TicketPurchaseManagement management;

    private Event event;
    private Attendee attendee;
    private Venue venue;
    private Ticket ticket;

    private final Long EVENT_ID = 1L;
    private final Long ATTENDEE_ID = 1L;

    private final LocalDateTime FIXED_NOW =
            LocalDateTime.of(2026, 12, 11, 10, 0);

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-12-11T10:00:00Z"),
            ZoneOffset.UTC
    );

    @BeforeEach
    void setUp() {
        ticketStore = mock(TicketStore.class);
        eventStore = mock(EventStore.class);
        attendeeStore = mock(AttendeeStore.class);
        ticketPricingRule = mock(TicketPricingRule.class);

        management = new TicketPurchaseManagement(
                ticketStore,
                eventStore,
                attendeeStore,
                ticketPricingRule,
                clock
        );

        event = mock(Event.class);
        attendee = mock(Attendee.class);
        venue = mock(Venue.class);
        ticket = mock(Ticket.class);

        when(eventStore.findById(EVENT_ID))
                .thenReturn(Optional.of(event));

        when(attendeeStore.findById(ATTENDEE_ID))
                .thenReturn(Optional.of(attendee));

        when(event.getEventDate())
                .thenReturn(FIXED_NOW.plusDays(30));

        when(event.getVenue()).thenReturn(venue);
        when(venue.getCapacity()).thenReturn(100);
        when(ticket.getBasePrice()).thenReturn(5000.0);

        when(ticketStore.findByEventId(EVENT_ID))
                .thenReturn(List.of());
    }

    @Test
    void shouldPurchaseTicketSuccessfully() {
        when(ticketStore.save(ticket)).thenReturn(ticket);

        Ticket result = management.purchaseTicket(
                EVENT_ID,
                ATTENDEE_ID,
                ticket
        );

        assertSame(ticket, result);

        verify(ticket).setId(null);
        verify(ticket).setEvent(event);
        verify(ticket).setAttendee(attendee);
        verify(ticket).setPurchaseDate(FIXED_NOW);
        verify(ticketStore).save(ticket);
    }

    @Test
    void shouldRejectPurchaseWhenTicketIsNull() {
        assertThrows(
                InvalidRequestException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        null
                )
        );

        verifyNoInteractions(eventStore, attendeeStore, ticketStore);
    }

    @Test
    void shouldRejectPurchaseForPastEvent() {
        when(event.getEventDate())
                .thenReturn(FIXED_NOW.minusDays(1));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldRejectPurchaseWhenVenueCapacityIsReached() {
        when(venue.getCapacity()).thenReturn(1);

        when(ticketStore.findByEventId(EVENT_ID))
                .thenReturn(List.of(mock(Ticket.class)));

        assertThrows(
                BusinessRuleViolationException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenEventDoesNotExist() {
        when(eventStore.findById(EVENT_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }

    @Test
    void shouldThrowExceptionWhenAttendeeDoesNotExist() {
        when(attendeeStore.findById(ATTENDEE_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> management.purchaseTicket(
                        EVENT_ID,
                        ATTENDEE_ID,
                        ticket
                )
        );

        verify(ticketStore, never()).save(any());
    }
}
