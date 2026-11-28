package com.farol.farol_backend;

import com.farol.farol_backend.controller.ApiExceptionHandler;
import com.farol.farol_backend.service.ai.AiTemporarilyUnavailableException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ExceptionController())
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void ordinaryResponseStatusExceptionUsesSpringDefaultHandling() throws Exception {
        var result = mockMvc.perform(get("/common-error"))
                .andExpect(status().isBadRequest())
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertFalse(body.contains("\"codigo\""));
        assertFalse(body.contains("AI_TEMPORARILY_UNAVAILABLE"));
    }

    @Test
    void aiResponseStatusExceptionUsesStableStructuredBody() throws Exception {
        mockMvc.perform(get("/ai-error"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.codigo").value("AI_TEMPORARILY_UNAVAILABLE"))
                .andExpect(jsonPath("$.erro").value(AiTemporarilyUnavailableException.MESSAGE));
    }

    @RestController
    static class ExceptionController {
        @GetMapping("/common-error")
        void commonError() {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "erro comum");
        }

        @GetMapping("/ai-error")
        void aiError() {
            throw new AiTemporarilyUnavailableException();
        }
    }
}
