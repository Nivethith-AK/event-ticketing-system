package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.VenueManagement;
import com.nivethith.eventticketingsystem.domain.Venue;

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

@WebMvcTest(VenueController.class)
class VenueControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private VenueManagement venueManagement;

    @Test
    void shouldGetAllVenues() throws Exception {
        when(venueManagement.findAllVenues())
                .thenReturn(List.of());

        mockMvc.perform(get("/api/venues"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        verify(venueManagement).findAllVenues();
    }

    @Test
    void shouldGetVenueById() throws Exception {
        Venue venue = new Venue(
                1L,
                "Colombo Convention Centre",
                "Colombo",
                1000
        );

        when(venueManagement.findVenueById(1L))
                .thenReturn(venue);

        mockMvc.perform(get("/api/venues/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Colombo Convention Centre"))
                .andExpect(jsonPath("$.capacity").value(1000));

        verify(venueManagement).findVenueById(1L);
    }

    @Test
    void shouldCreateVenue() throws Exception {
        Venue venue = new Venue(
                1L,
                "Colombo Convention Centre",
                "Colombo",
                1000
        );

        when(venueManagement.createVenue(any(Venue.class)))
                .thenReturn(venue);

        String requestBody = """
                {
                    "name": "Colombo Convention Centre",
                    "location": "Colombo",
                    "capacity": 1000
                }
                """;

        mockMvc.perform(post("/api/venues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name")
                        .value("Colombo Convention Centre"))
                .andExpect(jsonPath("$.capacity").value(1000));

        verify(venueManagement).createVenue(any(Venue.class));
    }

    @Test
    void shouldUpdateVenue() throws Exception {
        Venue venue = new Venue(
                1L,
                "Updated Convention Centre",
                "Colombo",
                1500
        );

        when(venueManagement.updateVenue(
                eq(1L),
                any(Venue.class)
        )).thenReturn(venue);

        String requestBody = """
                {
                    "name": "Updated Convention Centre",
                    "location": "Colombo",
                    "capacity": 1500
                }
                """;

        mockMvc.perform(put("/api/venues/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Updated Convention Centre"))
                .andExpect(jsonPath("$.capacity").value(1500));

        verify(venueManagement).updateVenue(
                eq(1L),
                any(Venue.class)
        );
    }

    @Test
    void shouldDeleteVenue() throws Exception {
        doNothing().when(venueManagement).deleteVenue(1L);

        mockMvc.perform(delete("/api/venues/1"))
                .andExpect(status().isNoContent());

        verify(venueManagement).deleteVenue(1L);
    }
}
