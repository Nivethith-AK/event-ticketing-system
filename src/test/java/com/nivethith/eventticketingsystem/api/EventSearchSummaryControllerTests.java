package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.EventManagement;
import com.nivethith.eventticketingsystem.application.EventSummary;
import com.nivethith.eventticketingsystem.domain.Event;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(EventController.class)
class EventSearchSummaryControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EventManagement eventManagement;

    @Test
    void shouldSearchEvents() throws Exception {

        Event event = new Event(
                1L,
                "Technology Summit",
                "Technology conference",
                null,
                null
        );

        when(eventManagement.searchEvents("technology"))
                .thenReturn(List.of(event));

        mockMvc.perform(get("/api/events/search")
                        .param("query", "technology"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Technology Summit"));

        verify(eventManagement).searchEvents("technology");
    }

    @Test
    void shouldReturnEventSummary() throws Exception {

        when(eventManagement.getEventSummary())
                .thenReturn(new EventSummary(5, 2));

        mockMvc.perform(get("/api/events/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEvents").value(5))
                .andExpect(jsonPath("$.totalVenues").value(2));

        verify(eventManagement).getEventSummary();
    }
}
