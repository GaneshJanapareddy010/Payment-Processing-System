package com.payment.processor.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {
    private JwtTokenProvider tokenProvider;

    @BeforeEach
    void setUp() throws Exception {
        tokenProvider = new JwtTokenProvider();
        setField(tokenProvider, "jwtSecret", "01234567890123456789012345678901");
        setField(tokenProvider, "jwtExpiration", 3_600_000L); // 1 hour
    }

    @Test
    void generateAndValidateToken_shouldReturnUsernameAndValid() {
        String token = tokenProvider.generateToken("alice");

        assertNotNull(token);
        assertTrue(tokenProvider.validateToken(token));
        assertEquals("alice", tokenProvider.getUsernameFromToken(token));
        Date expiry = tokenProvider.getExpirationDateFromToken(token);
        assertNotNull(expiry);
        assertTrue(expiry.after(new Date()));
    }

    @Test
    void validateToken_shouldReturnFalseForTamperedToken() {
        String token = tokenProvider.generateToken("bob");
        String tampered = token + "junk";

        assertFalse(tokenProvider.validateToken(tampered));
    }

    private void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}

