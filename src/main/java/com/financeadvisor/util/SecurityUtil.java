package com.financeadvisor.util;

import com.financeadvisor.exception.UnauthorizedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public class SecurityUtil {

    private SecurityUtil() {
    }

    /**
     * @return the email of the authenticated user, or {@code null} when the request is anonymous.
     */
    public static String getCurrentUserEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        return authentication.getName();
    }

    /**
     * @throws UnauthorizedException when there is no authenticated user on the security context.
     */
    public static String requireCurrentUserEmail() {
        String email = getCurrentUserEmail();
        if (email == null || email.isBlank()) {
            throw new UnauthorizedException("Authentication is required for this request");
        }
        return email;
    }
}
