package com.nivethith.eventticketingsystem;

import com.nivethith.eventticketingsystem.domain.Attendee;
import com.nivethith.eventticketingsystem.domain.Event;
import com.nivethith.eventticketingsystem.domain.Venue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class EventTicketingIntegrationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void shouldExposeInitialSampleDataAndOpenApiDocs() throws Exception {
        mockMvc.perform(get("/api/venues"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        mockMvc.perform(get("/api/attendees"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        mockMvc.perform(get("/api/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        mockMvc.perform(get("/api/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)));

        mockMvc.perform(get("/api/events/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalEvents").value(5))
                .andExpect(jsonPath("$.totalVenues").value(5))
                .andExpect(jsonPath("$.totalCapacity").value(7800))
                .andExpect(jsonPath("$.totalTicketsSold").value(5))
                .andExpect(jsonPath("$.availableTickets").value(7795));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/api/events")))
                .andExpect(content().string(containsString("/api/tickets")))
                .andExpect(content().string(containsString("/api/waitlist")));
    }

    @Test
    void shouldSupportFullPurchaseEarlyBirdWaitlistAndCancellationPromotionFlow()
            throws Exception {
        String venueJson = objectMapper.writeValueAsString(
                new Venue(null, "VIP Lounge", "Colombo", 1));
        MvcResult venueResult = mockMvc.perform(post("/api/venues")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(venueJson))
                .andExpect(status().isCreated())
                .andReturn();
        long venueId = readId(venueResult);

        String eventJson = objectMapper.writeValueAsString(
                new Event(null, "Exclusive Acoustic Night", "Limited seats",
                        LocalDateTime.now().plusDays(45), null));
        MvcResult eventResult = mockMvc.perform(post("/api/events")
                        .param("venueId", String.valueOf(venueId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(eventJson))
                .andExpect(status().isCreated())
                .andReturn();
        long eventId = readId(eventResult);

        long firstAttendeeId = readId(mockMvc.perform(post("/api/attendees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Attendee(null, "First Buyer", "first@example.com"))))
                .andExpect(status().isCreated())
                .andReturn());

        long secondAttendeeId = readId(mockMvc.perform(post("/api/attendees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new Attendee(null, "Waiting Buyer", "waiting@example.com"))))
                .andExpect(status().isCreated())
                .andReturn());

        String ticketBody = """
                {
                    "ticketType": "VIP",
                    "basePrice": 1000.0
                }
                """;
        MvcResult ticketResult = mockMvc.perform(post(
                        "/api/tickets/events/" + eventId + "/attendees/" + firstAttendeeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketType").value("VIP"))
                .andReturn();
        long ticketId = readId(ticketResult);

        // VIP (1.5 * 1000 = 1500) with 10% early-bird discount (>= 30 days) = 1350.0
        mockMvc.perform(get("/api/tickets/" + ticketId + "/price"))
                .andExpect(status().isOk())
                .andExpect(content().string("1350.0"));

        // Event is sold out
        mockMvc.perform(post(
                        "/api/tickets/events/" + eventId + "/attendees/" + secondAttendeeId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ticketBody))
                .andExpect(status().isConflict());

        // Second attendee joins waitlist
        mockMvc.perform(post(
                        "/api/waitlist/events/" + eventId + "/attendees/" + secondAttendeeId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.attendee.id").value(secondAttendeeId));

        mockMvc.perform(get("/api/waitlist/events/" + eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Cancel first buyer's ticket -> promotes second attendee automatically
        mockMvc.perform(delete("/api/tickets/" + ticketId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tickets/" + ticketId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ticketType").value("VIP"))
                .andExpect(jsonPath("$.basePrice").value(1000.0))
                .andExpect(jsonPath("$.attendee.id").value(secondAttendeeId));

        mockMvc.perform(get("/api/waitlist/events/" + eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Cancel promoted ticket when waitlist is empty -> ticket is deleted
        mockMvc.perform(delete("/api/tickets/" + ticketId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/tickets/" + ticketId))
                .andExpect(status().isNotFound());
    }

    private long readId(MvcResult result) throws Exception {
        JsonNode node = objectMapper.readTree(result.getResponse().getContentAsString());
        return node.get("id").asLong();
    }
}
