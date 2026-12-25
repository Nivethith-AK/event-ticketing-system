package com.nivethith.eventticketingsystem.errors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;

@WebMvcTest(controllers = ExceptionTestController.class)
@Import(GlobalExceptionHandler.class)
class GlobalExceptionHandlerTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn404WhenResourceIsNotFound() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound());
    }

    @Test
    void shouldReturn400WhenRequestIsInvalid() throws Exception {
        mockMvc.perform(get("/test/invalid-request"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldReturn409WhenBusinessRuleIsViolated() throws Exception {
        mockMvc.perform(get("/test/business-conflict"))
                .andExpect(status().isConflict());
    }

    @Test
    void shouldReturnConsistent400WhenRequiredParameterIsMissing() throws Exception {
        mockMvc.perform(get("/test/required-parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Required request parameter 'id' is missing."));
    }

    @Test
    void shouldReturnConsistent400WhenParameterHasInvalidType() throws Exception {
        mockMvc.perform(get("/test/required-parameter").param("id", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "Request parameter 'id' has an invalid value."));
    }

    @Test
    void shouldReturnConsistent400WhenJsonBodyIsMalformed() throws Exception {
        mockMvc.perform(post("/test/malformed-json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(
                        "The request body is missing, malformed, or invalid."));
    }

    @Test
    void shouldReturnConsistent405WhenHttpMethodIsNotSupported() throws Exception {
        mockMvc.perform(post("/test/not-found"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.status").value(405))
                .andExpect(jsonPath("$.message").value(
                        "HTTP method 'POST' is not supported for this endpoint."));
    }
}
