package com.financeadvisor;

import com.financeadvisor.entity.User;
import com.financeadvisor.security.Role;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

/** Helpers for building authenticated security contexts and users in unit tests. */
public final class TestAuthentication {

    public static final String EMAIL = "user@example.com";

    private TestAuthentication() {
    }

    public static User user() {
        return user(1L, EMAIL);
    }

    public static User user(Long id, String email) {
        return User.builder()
                .id(id)
                .name("Test User")
                .email(email)
                .password("encoded-password")
                .role(Role.USER)
                .isLocked(false)
                .failedLoginAttempts(0)
                .build();
    }

    public static void authenticate(String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                email, "password", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }

    public static void clear() {
        SecurityContextHolder.clearContext();
    }
}
