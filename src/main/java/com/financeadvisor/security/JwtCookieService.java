package com.financeadvisor.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

/**
 * Issues and clears the httpOnly cookie that carries the access token, so the
 * token is never readable from JavaScript.
 */
@Component
public class JwtCookieService {

    public static final String COOKIE_NAME = "access_token";

    private final boolean secure;
    private final String sameSite;
    private final Duration maxAge;

    public JwtCookieService(@Value("${app.jwt.cookie.secure:false}") boolean secure,
                            @Value("${app.jwt.cookie.same-site:Lax}") String sameSite,
                            @Value("${app.jwt.expiration}") long jwtExpirationMs) {
        this.secure = secure;
        this.sameSite = sameSite;
        this.maxAge = Duration.ofMillis(jwtExpirationMs);
    }

    public HttpHeaders issue(String token) {
        return headersWith(build(token, maxAge));
    }

    public HttpHeaders clear() {
        return headersWith(build("", Duration.ZERO));
    }

    public Optional<String> readToken(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(cookie -> COOKIE_NAME.equals(cookie.getName()))
                .map(Cookie::getValue)
                .filter(value -> value != null && !value.isBlank())
                .findFirst();
    }

    private ResponseCookie build(String value, Duration age) {
        return ResponseCookie.from(COOKIE_NAME, value)
                .httpOnly(true)
                .secure(secure)
                .sameSite(sameSite)
                .path("/")
                .maxAge(age)
                .build();
    }

    private HttpHeaders headersWith(ResponseCookie cookie) {
        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.SET_COOKIE, cookie.toString());
        return headers;
    }
}
