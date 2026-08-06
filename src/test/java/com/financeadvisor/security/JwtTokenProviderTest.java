package com.financeadvisor.security;

import com.financeadvisor.TestAuthentication;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private static final String SECRET = "unit-test-secret-key-for-jwt-token-signing-1234567890";

    private JwtTokenProvider provider;
    private CustomUserDetails userDetails;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider();
        ReflectionTestUtils.setField(provider, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(provider, "jwtExpirationMs", 3_600_000L);
        provider.init();
        userDetails = new CustomUserDetails(TestAuthentication.user());
    }

    private Authentication authentication() {
        return new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
    }

    @Test
    void generatedTokenIsValidAndCarriesSubject() {
        String token = provider.generateToken(authentication());

        assertThat(provider.validateToken(token)).isTrue();
        assertThat(provider.getUsernameFromToken(token)).isEqualTo(TestAuthentication.EMAIL);
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() {
        String foreignToken = Jwts.builder()
                .setSubject(TestAuthentication.EMAIL)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor("a-completely-different-secret-key-value-0987654321".getBytes(StandardCharsets.UTF_8)),
                        SignatureAlgorithm.HS256)
                .compact();

        assertThat(provider.validateToken(foreignToken)).isFalse();
    }

    @Test
    void expiredTokenIsRejected() {
        ReflectionTestUtils.setField(provider, "jwtExpirationMs", -1_000L);

        String expiredToken = provider.generateToken(authentication());

        assertThat(provider.validateToken(expiredToken)).isFalse();
    }

    @Test
    void malformedTokenIsRejected() {
        assertThat(provider.validateToken("not-a-jwt")).isFalse();
    }

    @Test
    void getAuthenticationBuildsAuthenticatedTokenWithoutCredentials() {
        String token = provider.generateToken(authentication());

        Authentication authentication = provider.getAuthentication(token, userDetails);

        assertThat(authentication.getPrincipal()).isSameAs(userDetails);
        assertThat(authentication.getCredentials()).isNull();
        assertThat(authentication.isAuthenticated()).isTrue();
        assertThat(authentication.getAuthorities()).extracting(Object::toString).containsExactly("ROLE_USER");
    }
}
