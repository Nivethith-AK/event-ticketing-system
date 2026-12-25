package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.InMemoryAttendeeStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryWaitlistStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
}
