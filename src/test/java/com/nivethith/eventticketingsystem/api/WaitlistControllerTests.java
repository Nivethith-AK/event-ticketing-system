package com.nivethith.eventticketingsystem.api;

import com.nivethith.eventticketingsystem.application.WaitlistManagement;
import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import com.nivethith.eventticketingsystem.domain.WaitlistEntry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(WaitlistController.class)
class WaitlistControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WaitlistManagement waitlistManagement;

    @Test
    void shouldCreateWaitlistEntry() throws Exception {
        Event event = new Event(1L, "Music Festival", "Live event",
                LocalDateTime.of(2027, 5, 20, 10, 0),
                new Venue(1L, "Main Hall", "Colombo", 100));
        Attendee attendee = new Attendee(2L, "Test Attendee",
                "test@example.com");
        WaitlistEntry entry = new WaitlistEntry(
                3L, event, attendee, LocalDateTime.of(2026, 12, 16, 10, 0));
        when(waitlistManagement.joinWaitlist(1L, 2L)).thenReturn(entry);

        mockMvc.perform(post(
                        "/api/waitlist/events/1/attendees/2"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.event.id").value(1))
                .andExpect(jsonPath("$.attendee.id").value(2));

        verify(waitlistManagement).joinWaitlist(1L, 2L);
    }

    @Test
    void shouldGetWaitlistForEvent() throws Exception {
        Event event = new Event(1L, "Music Festival", "Live event",
                LocalDateTime.of(2027, 5, 20, 10, 0),
                new Venue(1L, "Main Hall", "Colombo", 100));
        Attendee attendee = new Attendee(2L, "Test Attendee",
                "test@example.com");
        WaitlistEntry entry = new WaitlistEntry(
                3L, event, attendee, LocalDateTime.of(2026, 12, 16, 10, 0));
        when(waitlistManagement.findWaitlistByEvent(1L))
                .thenReturn(List.of(entry));

        mockMvc.perform(get("/api/waitlist/events/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(3))
                .andExpect(jsonPath("$[0].attendee.id").value(2));

        verify(waitlistManagement).findWaitlistByEvent(1L);
    }

    @Test
    void shouldRemoveWaitlistEntry() throws Exception {
        doNothing().when(waitlistManagement).removeWaitlistEntry(3L);

        mockMvc.perform(delete("/api/waitlist/3"))
                .andExpect(status().isNoContent());

        verify(waitlistManagement).removeWaitlistEntry(3L);
    }
}
