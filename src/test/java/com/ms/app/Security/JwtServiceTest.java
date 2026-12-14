package com.ms.app.Security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {
    private final JwtService jwtService = new JwtService();

    @BeforeEach
    void setSecretKey() {
        ReflectionTestUtils.setField(jwtService, "SECRET_KEY", "0123456789abcdef0123456789abcdef");
    }

    @Test
    void extractsClaimsFromValidToken() {
        String token = jwtService.generateToken("test-user", 42L);

        var claims = jwtService.extractClaims(token).orElseThrow();

        assertEquals("test-user", claims.getSubject());
        assertEquals("42", claims.getId());
    }

    @Test
    void rejectsMalformedTokenWithoutThrowing() {
        assertTrue(jwtService.extractClaims("not-a-jwt").isEmpty());
    }
}
