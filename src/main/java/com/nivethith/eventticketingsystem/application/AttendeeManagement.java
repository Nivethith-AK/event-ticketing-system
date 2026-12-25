package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.InMemoryTicketStore;
import com.nivethith.eventticketingsystem.storage.InMemoryWaitlistStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import com.nivethith.eventticketingsystem.storage.WaitlistStore;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AttendeeManagement {

    private static final String EMAIL_PATTERN =
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    private final AttendeeStore attendeeStore;
    private final TicketStore ticketStore;
    private final WaitlistStore waitlistStore;

    public AttendeeManagement(AttendeeStore attendeeStore) {
        this(attendeeStore, new InMemoryTicketStore(), new InMemoryWaitlistStore());
    }

    @Autowired
    public AttendeeManagement(
            AttendeeStore attendeeStore,
            TicketStore ticketStore,
            WaitlistStore waitlistStore
    ) {
        this.attendeeStore = attendeeStore;
        this.ticketStore = ticketStore;
        this.waitlistStore = waitlistStore;
    }

    public Attendee registerAttendee(Attendee attendee) {

        validateAttendee(attendee);

        synchronized (ticketStore) {
            ensureEmailUnique(attendee.getEmail(), null);

            attendee.setId(null);
            attendee.setEmail(attendee.getEmail().trim());

            return attendeeStore.save(attendee);
        }
    }

    public Attendee updateAttendee(
            Long id,
            Attendee updatedAttendee
    ) {

        validateAttendee(updatedAttendee);

        synchronized (ticketStore) {
            findAttendeeById(id);
            ensureEmailUnique(updatedAttendee.getEmail(), id);

            updatedAttendee.setId(id);
            updatedAttendee.setEmail(updatedAttendee.getEmail().trim());

            Attendee saved = attendeeStore.save(updatedAttendee);

            for (Ticket ticket : ticketStore.findAll()) {
                if (ticket.getAttendee() != null
                        && id.equals(ticket.getAttendee().getId())) {
                    ticket.setAttendee(saved);
                    ticketStore.save(ticket);
                }
            }
            for (WaitlistEntry entry : waitlistStore.findAll()) {
                if (entry.getAttendee() != null
                        && id.equals(entry.getAttendee().getId())) {
                    entry.setAttendee(saved);
                    waitlistStore.save(entry);
                }
            }

            return saved;
        }
    }

    public Attendee findAttendeeById(Long id) {

        return attendeeStore.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Attendee not found with ID: " + id
                        )
                );
    }

    public List<Attendee> findAllAttendees() {
        return attendeeStore.findAll();
    }

    public void deleteAttendee(Long id) {

        synchronized (ticketStore) {
            if (attendeeStore.findById(id).isPresent()) {
                boolean hasTickets = ticketStore.findAll().stream()
                        .anyMatch(ticket -> ticket.getAttendee() != null
                                && id.equals(ticket.getAttendee().getId()));

                if (hasTickets) {
                    throw new BusinessRuleViolationException(
                            "Cannot delete an attendee who holds active tickets."
                    );
                }

                for (WaitlistEntry entry : waitlistStore.findAll()) {
                    if (entry.getAttendee() != null
                            && id.equals(entry.getAttendee().getId())
                            && entry.getId() != null) {
                        waitlistStore.deleteById(entry.getId());
                    }
                }
            }

            if (!attendeeStore.deleteById(id)) {
                throw new ResourceNotFoundException(
                        "Attendee not found with ID: " + id
                );
            }
        }
    }

    private void ensureEmailUnique(String email, Long excludeAttendeeId) {
        String normalizedEmail = email.trim().toLowerCase();
        boolean duplicate = attendeeStore.findAll().stream()
                .filter(existing -> existing.getEmail() != null)
                .filter(existing -> excludeAttendeeId == null
                        || !excludeAttendeeId.equals(existing.getId()))
                .anyMatch(existing -> existing.getEmail().trim().toLowerCase()
                        .equals(normalizedEmail));

        if (duplicate) {
            throw new BusinessRuleViolationException(
                    "An attendee with this email address is already registered."
            );
        }
    }

    private void validateAttendee(Attendee attendee) {

        if (attendee == null) {
            throw new InvalidRequestException(
                    "Attendee information is required."
            );
        }

        if (attendee.getFullName() == null ||
                attendee.getFullName().isBlank()) {
            throw new InvalidRequestException(
                    "Attendee name is required."
            );
        }

        if (attendee.getEmail() == null ||
                !attendee.getEmail().trim().matches(EMAIL_PATTERN)) {
            throw new InvalidRequestException(
                    "A valid attendee email address is required."
            );
        }
    }
}
