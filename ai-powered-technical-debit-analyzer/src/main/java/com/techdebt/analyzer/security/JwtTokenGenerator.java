package com.techdebt.analyzer.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;

/**
 * Command-line utility for minting a JWT compatible with this application's
 * {@code security.jwt.secret}. This app has no HTTP login endpoint by
 * design (tokens are expected to be pre-issued out-of-band); this class is
 * the local-dev/testing equivalent of that out-of-band issuer.
 *
 * Usage:
 *   mvn compile exec:java \
 *     -Dexec.mainClass=com.techdebt.analyzer.security.JwtTokenGenerator \
 *     -Dexec.args="mySecretBase64== myuser 24"
 *
 * Args: [0] base64 secret (must match security.jwt.secret / JWT_SECRET),
 *       [1] subject (optional, default "cli-user"),
 *       [2] expiry in hours (optional, default 24)
 */
public final class JwtTokenGenerator {

    private JwtTokenGenerator() {
    }

    public static void main(String[] args) {
        if (args.length < 1) {
            System.err.println("Usage: JwtTokenGenerator <base64-secret> [subject] [expiryHours]");
            System.exit(1);
        }
        String secret = args[0];
        String subject = args.length > 1 ? args[1] : "cli-user";
        long expiryHours = args.length > 2 ? Long.parseLong(args[2]) : 24;

        String token = generate(secret, subject, "tech-debt-analyzer", expiryHours);
        System.out.println(token);
    }

    public static String generate(String base64Secret, String subject, String issuer, long expiryHours) {
        SecretKey key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(base64Secret));
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(subject)
                .issuer(issuer)
                .issuedAt(java.util.Date.from(now))
                .expiration(java.util.Date.from(now.plus(expiryHours, ChronoUnit.HOURS)))
                .claim("roles", java.util.List.of("USER"))
                .signWith(key)
                .compact();
    }
}
