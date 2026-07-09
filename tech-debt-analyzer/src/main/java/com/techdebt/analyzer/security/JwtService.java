package com.techdebt.analyzer.security;

import com.techdebt.analyzer.config.JwtProperties;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Base64;

/**
 * Validates pre-issued JWTs against a shared HMAC secret.
 *
 * This service intentionally has no "issue"/"login" capability - tokens
 * are expected to be minted out-of-band (e.g. by an identity provider, or
 * via the {@code com.techdebt.analyzer.security.JwtTokenGenerator}
 * command-line utility included for local development) and simply
 * presented as a Bearer token on every request.
 */
@Service
public class JwtService {

    private final JwtProperties properties;
    private SecretKey signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void init() {
        if (properties.getSecret() == null || properties.getSecret().isBlank()) {
            throw new IllegalStateException("security.jwt.secret must be configured (Base64-encoded, >= 256 bits).");
        }
        byte[] keyBytes = Base64.getDecoder().decode(properties.getSecret());
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    /**
     * Parses and validates the given compact JWT string (signature + expiry,
     * and issuer if one is configured). Throws {@link JwtException} (or a
     * subclass) if the token is invalid, malformed, or expired.
     */
    public Claims validateAndParse(String token) {
        var parser = Jwts.parser().verifyWith(signingKey).build();
        Claims claims = parser.parseSignedClaims(token).getPayload();

        if (properties.getExpectedIssuer() != null && !properties.getExpectedIssuer().isBlank()) {
            if (!properties.getExpectedIssuer().equals(claims.getIssuer())) {
                throw new JwtException("Unexpected issuer: " + claims.getIssuer());
            }
        }
        return claims;
    }
}
