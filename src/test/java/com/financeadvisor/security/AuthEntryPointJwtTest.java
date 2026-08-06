package com.financeadvisor.security;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

class AuthEntryPointJwtTest {

    @Test
    void writesUnauthorizedJsonBody() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();

        new AuthEntryPointJwt().commence(new MockHttpServletRequest(), response,
                new BadCredentialsException("bad credentials"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).isEqualTo("application/json");
        assertThat(response.getContentAsString()).isEqualTo("{\"success\":false,\"message\":\"Unauthorized\"}");
    }
}
