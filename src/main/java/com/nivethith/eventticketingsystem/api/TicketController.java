package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.domain.Ticket;
import com.nivethith.eventticketingsystem.application.TicketPurchaseManagement;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketPurchaseManagement ticketManagement;

    public TicketController(TicketPurchaseManagement ticketManagement) {
        this.ticketManagement = ticketManagement;
    }

    @Operation(summary = "Get all tickets")
    @GetMapping
    public List<Ticket> getAllTickets() {
        return ticketManagement.findAllTickets();
    }

    @Operation(summary = "Get a ticket by ID")
    @GetMapping("/{id}")
    public Ticket getTicketById(@PathVariable Long id) {
        return ticketManagement.findTicketById(id);
    }

    @Operation(summary = "Purchase a ticket")
    @PostMapping("/events/{eventId}/attendees/{attendeeId}")
    @ResponseStatus(HttpStatus.CREATED)
    public Ticket purchaseTicket(
            @PathVariable Long eventId,
            @PathVariable Long attendeeId,
            @RequestBody Ticket ticket) {
        return ticketManagement.purchaseTicket(
                eventId, attendeeId, ticket);
    }

    @Operation(summary = "Get tickets for an event")
    @GetMapping("/events/{eventId}")
    public List<Ticket> getTicketsByEvent(@PathVariable Long eventId) {
        return ticketManagement.findTicketsByEvent(eventId);
    }

    @Operation(summary = "Calculate a ticket price")
    @GetMapping("/{id}/price")
    public double calculateTicketPrice(@PathVariable Long id) {
        return ticketManagement.calculateTicketPrice(id);
    }

    @Operation(summary = "Cancel a ticket")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelTicket(@PathVariable Long id) {
        ticketManagement.cancelTicket(id);
    }
}

