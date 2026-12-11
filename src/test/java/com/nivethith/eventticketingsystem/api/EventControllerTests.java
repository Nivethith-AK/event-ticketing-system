package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.EventManagement;
import com.nivethith.eventticketingsystem.domain.Event;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EventController.class)
class EventControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventManagement eventManagement;

    @Test
    void shouldCreateEvent() throws Exception {
        Event event = new Event(
                1L,
                "Technology Summit",
                "Annual technology conference",
                LocalDateTime.of(2027, 5, 20, 10, 0),
                null
        );

        when(eventManagement.createEvent(any(Event.class), eq(1L)))
                .thenReturn(event);

        String requestBody = """
                {
                    "name": "Technology Summit",
                    "description": "Annual technology conference",
                    "eventDate": "2027-05-20T10:00:00"
                }
                """;

        mockMvc.perform(post("/api/events")
                        .param("venueId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Technology Summit"));

        verify(eventManagement).createEvent(any(Event.class), eq(1L));
    }

    @Test
    void shouldGetAllEvents() throws Exception {
        when(eventManagement.findAllEvents())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(eventManagement).findAllEvents();
    }

    @Test
    void shouldGetEventById() throws Exception {
        Event event = new Event(
                1L,
                "Technology Summit",
                "Annual technology conference",
                LocalDateTime.of(2027, 5, 20, 10, 0),
                null
        );

        when(eventManagement.findEventById(1L))
                .thenReturn(event);

        mockMvc.perform(get("/api/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Technology Summit"));

        verify(eventManagement).findEventById(1L);
    }

    @Test
    void shouldUpdateEvent() throws Exception {
        Event event = new Event(
                1L,
                "Updated Technology Summit",
                "Updated conference description",
                LocalDateTime.of(2027, 6, 20, 10, 0),
                null
        );

        when(eventManagement.updateEvent(
                eq(1L),
                any(Event.class),
                eq(1L)
        )).thenReturn(event);

        String requestBody = """
                {
                    "name": "Updated Technology Summit",
                    "description": "Updated conference description",
                    "eventDate": "2027-06-20T10:00:00"
                }
                """;

        mockMvc.perform(put("/api/events/1")
                        .param("venueId", "1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Updated Technology Summit"));

        verify(eventManagement).updateEvent(
                eq(1L),
                any(Event.class),
                eq(1L)
        );
    }

    @Test
    void shouldDeleteEvent() throws Exception {
        doNothing().when(eventManagement).deleteEvent(1L);

        mockMvc.perform(delete("/api/events/1"))
                .andExpect(status().isNoContent());

        verify(eventManagement).deleteEvent(1L);
    }
}
