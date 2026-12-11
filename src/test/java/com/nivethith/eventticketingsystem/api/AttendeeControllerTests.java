package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.AttendeeManagement;
import com.nivethith.eventticketingsystem.domain.Attendee;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AttendeeController.class)
class AttendeeControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AttendeeManagement attendeeManagement;

    @Test
    void shouldGetAllAttendees() throws Exception {
        when(attendeeManagement.findAllAttendees())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/attendees"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(attendeeManagement).findAllAttendees();
    }

    @Test
    void shouldGetAttendeeById() throws Exception {
        Attendee attendee = new Attendee(
                1L,
                "Nivethith",
                "nivethith@example.com"
        );

        when(attendeeManagement.findAttendeeById(1L))
                .thenReturn(attendee);

        mockMvc.perform(get("/api/attendees/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Nivethith"))
                .andExpect(jsonPath("$.email")
                        .value("nivethith@example.com"));

        verify(attendeeManagement).findAttendeeById(1L);
    }

    @Test
    void shouldRegisterAttendee() throws Exception {
        Attendee attendee = new Attendee(
                1L,
                "Nivethith",
                "nivethith@example.com"
        );

        when(attendeeManagement.registerAttendee(any(Attendee.class)))
                .thenReturn(attendee);

        String requestBody = """
                {
                    "fullName": "Nivethith",
                    "email": "nivethith@example.com"
                }
                """;

        mockMvc.perform(post("/api/attendees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.fullName").value("Nivethith"))
                .andExpect(jsonPath("$.email")
                        .value("nivethith@example.com"));

        verify(attendeeManagement)
                .registerAttendee(any(Attendee.class));
    }

    @Test
    void shouldUpdateAttendee() throws Exception {
        Attendee attendee = new Attendee(
                1L,
                "Updated Name",
                "updated@example.com"
        );

        when(attendeeManagement.updateAttendee(
                eq(1L),
                any(Attendee.class)
        )).thenReturn(attendee);

        String requestBody = """
                {
                    "fullName": "Updated Name",
                    "email": "updated@example.com"
                }
                """;

        mockMvc.perform(put("/api/attendees/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Updated Name"))
                .andExpect(jsonPath("$.email")
                        .value("updated@example.com"));

        verify(attendeeManagement).updateAttendee(
                eq(1L),
                any(Attendee.class)
        );
    }

    @Test
    void shouldDeleteAttendee() throws Exception {
        doNothing().when(attendeeManagement).deleteAttendee(1L);

        mockMvc.perform(delete("/api/attendees/1"))
                .andExpect(status().isNoContent());

        verify(attendeeManagement).deleteAttendee(1L);
    }
}
