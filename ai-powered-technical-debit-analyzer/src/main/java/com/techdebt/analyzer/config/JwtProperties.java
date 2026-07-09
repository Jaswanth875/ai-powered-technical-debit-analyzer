package com.techdebt.analyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "security.jwt")
public class JwtProperties {

    /** Base64-encoded HMAC secret used to verify pre-issued JWTs. */
    private String secret;
    /** If set, tokens must carry this issuer ("iss") claim to be accepted. */
    private String expectedIssuer;
    private List<String> publicPaths = List.of("/swagger-ui/**", "/v3/api-docs/**", "/actuator/health", "/error");

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public String getExpectedIssuer() {
        return expectedIssuer;
    }

    public void setExpectedIssuer(String expectedIssuer) {
        this.expectedIssuer = expectedIssuer;
    }

    public List<String> getPublicPaths() {
        return publicPaths;
    }

    public void setPublicPaths(List<String> publicPaths) {
        this.publicPaths = publicPaths;
    }
}
