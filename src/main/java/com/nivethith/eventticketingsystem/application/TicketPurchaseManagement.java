package com.nivethith.eventticketingsystem.application;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.errors.ResourceNotFoundException;
import com.nivethith.eventticketingsystem.errors.InvalidRequestException;
import com.nivethith.eventticketingsystem.errors.BusinessRuleViolationException;
import com.nivethith.eventticketingsystem.pricing.TicketPricingRule;
import com.nivethith.eventticketingsystem.storage.AttendeeStore;
import com.nivethith.eventticketingsystem.storage.EventStore;
import com.nivethith.eventticketingsystem.storage.TicketStore;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class TicketPurchaseManagement {

    private final TicketStore ticketStore;
    private final EventStore eventStore;
    private final AttendeeStore attendeeStore;
    private final TicketPricingRule ticketPricingRule;
    private final Clock clock;

    public TicketPurchaseManagement(
            TicketStore ticketStore,
            EventStore eventStore,
            AttendeeStore attendeeStore,
            TicketPricingRule ticketPricingRule,
            Clock clock
    ) {
        this.ticketStore = ticketStore;
        this.eventStore = eventStore;
        this.attendeeStore = attendeeStore;
        this.ticketPricingRule = ticketPricingRule;
        this.clock = clock;
    }

    public Ticket purchaseTicket(
            Long eventId,
            Long attendeeId,
            Ticket ticket
    ) {

        if (ticket == null) {
            throw new InvalidRequestException(
                    "Ticket information is required."
            );
        }

        Event event = eventStore.findById(eventId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Event not found with ID: " + eventId
                        )
                );

        Attendee attendee = attendeeStore.findById(attendeeId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Attendee not found with ID: " + attendeeId
                        )
                );

        validatePurchase(event, ticket);

        Venue venue = event.getVenue();

        List<Ticket> soldTickets =
                ticketStore.findByEventId(eventId);

        if (soldTickets.size() >= venue.getCapacity()) {
            throw new BusinessRuleViolationException(
                    "The event is sold out. Venue capacity has been reached."
            );
        }

        ticket.setId(null);
        ticket.setEvent(event);
        ticket.setAttendee(attendee);
        ticket.setPurchaseDate(LocalDateTime.now(clock));

        return ticketStore.save(ticket);
    }

    public Ticket findTicketById(Long id) {

        return ticketStore.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Ticket not found with ID: " + id
                        )
                );
    }

    public List<Ticket> findAllTickets() {
        return ticketStore.findAll();
    }

    public List<Ticket> findTicketsByEvent(Long eventId) {

        if (eventStore.findById(eventId).isEmpty()) {
            throw new ResourceNotFoundException(
                    "Event not found with ID: " + eventId
            );
        }

        return ticketStore.findByEventId(eventId);
    }

    public double calculateTicketPrice(Long ticketId) {

        Ticket ticket = findTicketById(ticketId);

        return ticketPricingRule.calculatePrice(ticket);
    }

    public void cancelTicket(Long id) {

        if (!ticketStore.deleteById(id)) {
            throw new ResourceNotFoundException(
                    "Ticket not found with ID: " + id
            );
        }
    }

    private void validatePurchase(Event event, Ticket ticket) {

        if (event.getEventDate() == null) {
            throw new InvalidRequestException(
                    "The event must have a valid date."
            );
        }

        LocalDateTime currentDateTime = LocalDateTime.now(clock);

        if (event.getEventDate().isBefore(currentDateTime)) {
            throw new BusinessRuleViolationException(
                    "Tickets cannot be purchased for past events."
            );
        }

        if (event.getVenue() == null) {
            throw new BusinessRuleViolationException(
                    "The event must be assigned to a venue."
            );
        }

        if (event.getVenue().getCapacity() <= 0) {
            throw new BusinessRuleViolationException(
                    "The venue has an invalid capacity."
            );
        }

        if (!Double.isFinite(ticket.getBasePrice()) ||
                ticket.getBasePrice() <= 0) {
            throw new InvalidRequestException(
                    "Ticket base price must be greater than zero."
            );
        }
    }
}
