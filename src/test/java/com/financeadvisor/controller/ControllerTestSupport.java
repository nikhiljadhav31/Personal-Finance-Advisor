package com.financeadvisor.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.financeadvisor.exception.GlobalExceptionHandler;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

/** Builds a standalone MockMvc instance wired with the production exception handler. */
final class ControllerTestSupport {

    static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().registerModule(new JavaTimeModule());

    private ControllerTestSupport() {
    }

    static MockMvc mockMvc(Object controller) {
        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    static String json(Object body) {
        try {
            return OBJECT_MAPPER.writeValueAsString(body);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to serialize test payload", ex);
        }
    }
}
