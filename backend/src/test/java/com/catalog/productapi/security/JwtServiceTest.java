package com.catalog.productapi.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

class JwtServiceTest {

    private static final String SECRET =
            "dGhpc2lzYXRlc3RzZWNyZXRrZXlmb3Jwcm9kdWN0YXBpMjU2Yml0c21pbmltdW0xMjM0NTY=";

    @Test
    void generateAndValidateToken_succeedsForMatchingUser() {
        JwtService jwtService = new JwtService(SECRET, 60_000L);
        String token = jwtService.generateToken("alice", "ROLE_USER");
        UserDetails userDetails = User.withUsername("alice").password("x").roles("USER").build();

        assertEquals("alice", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, userDetails));
        assertEquals(60_000L, jwtService.getExpirationMs());
    }

    @Test
    void isTokenValid_returnsFalseForDifferentUserOrMalformedToken() {
        JwtService jwtService = new JwtService(SECRET, 60_000L);
        String token = jwtService.generateToken("alice", "ROLE_USER");
        UserDetails bob = User.withUsername("bob").password("x").roles("USER").build();

        assertFalse(jwtService.isTokenValid(token, bob));
        assertFalse(jwtService.isTokenValid("invalid.jwt.token", bob));
    }

    @Test
    void isTokenValid_returnsFalseWhenExpired() {
        JwtService expiredJwtService = new JwtService(SECRET, -1_000L);
        String token = expiredJwtService.generateToken("alice", "ROLE_USER");
        UserDetails alice = User.withUsername("alice").password("x").roles("USER").build();

        assertFalse(expiredJwtService.isTokenValid(token, alice));
    }
}
