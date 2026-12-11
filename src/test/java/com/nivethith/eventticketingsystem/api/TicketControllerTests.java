package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.TicketPurchaseManagement;
import com.nivethith.eventticketingsystem.domain.StandardTicket;
import com.nivethith.eventticketingsystem.domain.Ticket;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(TicketController.class)
class TicketControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TicketPurchaseManagement ticketManagement;

    @Test
    void shouldGetAllTickets() throws Exception {
        when(ticketManagement.findAllTickets())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(ticketManagement).findAllTickets();
    }

    @Test
    void shouldGetTicketById() throws Exception {
        StandardTicket ticket = new StandardTicket();
        ticket.setId(1L);
        ticket.setBasePrice(5000.0);

        when(ticketManagement.findTicketById(1L))
                .thenReturn(ticket);

        mockMvc.perform(get("/api/tickets/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.basePrice").value(5000.0));

        verify(ticketManagement).findTicketById(1L);
    }

    @Test
    void shouldPurchaseTicket() throws Exception {
        StandardTicket ticket = new StandardTicket();
        ticket.setId(1L);
        ticket.setBasePrice(5000.0);

        when(ticketManagement.purchaseTicket(
                eq(1L),
                eq(2L),
                any(Ticket.class)
        )).thenReturn(ticket);

        String requestBody = """
                {
                    "ticketType": "STANDARD",
                    "basePrice": 5000.0
                }
                """;

        mockMvc.perform(post(
                        "/api/tickets/events/1/attendees/2")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.basePrice").value(5000.0));

        verify(ticketManagement).purchaseTicket(
                eq(1L),
                eq(2L),
                any(Ticket.class)
        );
    }

    @Test
    void shouldGetTicketsForAnEvent() throws Exception {
        when(ticketManagement.findTicketsByEvent(1L))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/tickets/events/1"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(ticketManagement).findTicketsByEvent(1L);
    }

    @Test
    void shouldCalculateTicketPrice() throws Exception {
        when(ticketManagement.calculateTicketPrice(1L))
                .thenReturn(5500.0);

        mockMvc.perform(get("/api/tickets/1/price"))
                .andExpect(status().isOk())
                .andExpect(content().string("5500.0"));

        verify(ticketManagement).calculateTicketPrice(1L);
    }

    @Test
    void shouldCancelTicket() throws Exception {
        doNothing().when(ticketManagement).cancelTicket(1L);

        mockMvc.perform(delete("/api/tickets/1"))
                .andExpect(status().isNoContent());

        verify(ticketManagement).cancelTicket(1L);
    }
}
