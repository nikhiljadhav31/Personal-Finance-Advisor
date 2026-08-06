package com.financeadvisor.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.cors.CorsConfiguration;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    private SecurityConfig config;

    @BeforeEach
    void setUp() {
        config = new SecurityConfig(jwtAuthenticationFilter);
    }

    @Test
    void corsConfigurationAllowsFrontendVerbsWithoutCredentials() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/categories");

        CorsConfiguration corsConfiguration = config.corsConfigurationSource().getCorsConfiguration(request);

        assertThat(corsConfiguration).isNotNull();
        assertThat(corsConfiguration.getAllowedOrigins()).containsExactly("*");
        assertThat(corsConfiguration.getAllowedMethods())
                .containsExactly("GET", "POST", "PUT", "DELETE", "OPTIONS");
        assertThat(corsConfiguration.getAllowedHeaders()).containsExactly("*");
        assertThat(corsConfiguration.getAllowCredentials()).isFalse();
    }

    @Test
    void passwordEncoderHashesAndMatchesPasswords() {
        var encoder = config.passwordEncoder();

        String hash = encoder.encode("password");

        assertThat(hash).isNotEqualTo("password");
        assertThat(encoder.matches("password", hash)).isTrue();
        assertThat(encoder.matches("wrong", hash)).isFalse();
    }
}
