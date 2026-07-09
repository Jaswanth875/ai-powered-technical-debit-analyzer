package com.techdebt.analyzer.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "AI-Powered Technical Debt Analyzer API",
                version = "1.0.0",
                description = "Scans Java codebases (via zip upload or GitHub repository URL) for technical-debt " +
                        "smells, enriches findings with an AI (Ollama) semantic review, and scores overall debt."
        ),
        security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Provide a pre-issued JWT as: Bearer <token>. See README for how to mint one locally."
)
public class OpenApiConfig {
}
