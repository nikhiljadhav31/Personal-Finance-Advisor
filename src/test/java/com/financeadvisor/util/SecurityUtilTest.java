package com.financeadvisor.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityUtilTest {

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void returnsNullWhenNoAuthenticationIsPresent() {
        assertThat(SecurityUtil.getCurrentUserEmail()).isNull();
    }

    @Test
    void returnsEmailOfAuthenticatedPrincipal() {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                "user@example.com", "password", List.of(new SimpleGrantedAuthority("ROLE_USER"))));

        assertThat(SecurityUtil.getCurrentUserEmail()).isEqualTo("user@example.com");
    }

    @Test
    void returnsNullWhenAuthenticationIsNotAuthenticated() {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("user@example.com", "password"));

        assertThat(SecurityUtil.getCurrentUserEmail()).isNull();
    }

    @Test
    void returnsNameForAnonymousAuthentication() {
        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS"))));

        assertThat(SecurityUtil.getCurrentUserEmail()).isEqualTo("anonymousUser");
    }
}
