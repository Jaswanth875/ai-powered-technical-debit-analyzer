package com.techdebt.analyzer.controller;

import com.techdebt.analyzer.security.JwtTokenGenerator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that /api/** endpoints require a valid JWT, using the same
 * JwtTokenGenerator utility documented for local/dev token minting.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AnalysisControllerSecurityTest {

    @Value("${security.jwt.secret}")
    private String secret;

    @Value("${security.jwt.expected-issuer}")
    private String issuer;

    @org.springframework.beans.factory.annotation.Autowired
    private MockMvc mockMvc;

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/analysis"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithInvalidTokenIsRejected() throws Exception {
        mockMvc.perform(get("/api/analysis").header("Authorization", "Bearer garbage-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithValidTokenIsAccepted() throws Exception {
        String token = JwtTokenGenerator.generate(secret, "test-user", issuer, 1);
        mockMvc.perform(get("/api/analysis").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void swaggerUiIsAccessibleWithoutToken() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());
    }
}
