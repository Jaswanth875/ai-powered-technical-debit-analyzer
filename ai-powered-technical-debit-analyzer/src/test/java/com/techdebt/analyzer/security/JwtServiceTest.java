package com.techdebt.analyzer.security;

import com.techdebt.analyzer.config.JwtProperties;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {

    // 256-bit test secret, base64-encoded.
    private static final String SECRET = "dGVzdC1zZWNyZXQtZm9yLXVuaXQtdGVzdHMtb25seS1kby1ub3QtdXNlLWluLXByb2Q=";
    private static final String ISSUER = "tech-debt-analyzer";

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        JwtProperties properties = new JwtProperties();
        properties.setSecret(SECRET);
        properties.setExpectedIssuer(ISSUER);
        jwtService = new JwtService(properties);
        jwtService.init();
    }

    private String tokenWith(String subject, String issuer, Instant expiry) {
        SecretKey key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(SECRET));
        return Jwts.builder()
                .subject(subject)
                .issuer(issuer)
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(expiry))
                .signWith(key)
                .compact();
    }

    @Test
    void validTokenParsesSuccessfully() {
        String token = tokenWith("alice", ISSUER, Instant.now().plus(1, ChronoUnit.HOURS));
        var claims = jwtService.validateAndParse(token);
        assertEquals("alice", claims.getSubject());
    }

    @Test
    void expiredTokenIsRejected() {
        String token = tokenWith("alice", ISSUER, Instant.now().minus(1, ChronoUnit.HOURS));
        assertThrows(JwtException.class, () -> jwtService.validateAndParse(token));
    }

    @Test
    void wrongIssuerIsRejected() {
        String token = tokenWith("alice", "someone-else", Instant.now().plus(1, ChronoUnit.HOURS));
        assertThrows(JwtException.class, () -> jwtService.validateAndParse(token));
    }

    @Test
    void tokenSignedWithDifferentKeyIsRejected() {
        SecretKey otherKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(
                "b3RoZXItc2VjcmV0LWZvci11bml0LXRlc3RzLW9ubHktZG8tbm90LXVzZS1pbi1wcm9k"));
        String token = Jwts.builder()
                .subject("alice")
                .issuer(ISSUER)
                .expiration(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))
                .signWith(otherKey)
                .compact();
        assertThrows(JwtException.class, () -> jwtService.validateAndParse(token));
    }

    @Test
    void malformedTokenIsRejected() {
        assertThrows(Exception.class, () -> jwtService.validateAndParse("not-a-real-jwt"));
    }
}
