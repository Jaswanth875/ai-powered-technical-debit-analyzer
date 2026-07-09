package com.techdebt.analyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.techdebt.analyzer.config.OllamaProperties;
import com.techdebt.analyzer.model.DebtIssue;
import com.techdebt.analyzer.model.IssueSeverity;
import com.techdebt.analyzer.model.IssueType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Adds an "AI-powered" semantic review layer on top of the static metrics.
 *
 * For a bounded set of the riskiest files (highest static debt score), we
 * ask a locally-hosted Ollama model to identify issues a purely rule-based
 * scanner would miss: confusing logic, architectural smells, misleading
 * naming, risky patterns.
 *
 * Fails soft: if Ollama is disabled/unreachable or the call errors out,
 * the static analysis results are still returned - AI insight is additive.
 */
@Service
public class AIInsightService {

    private static final Logger log = LoggerFactory.getLogger(AIInsightService.class);

    private final OllamaProperties properties;
    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AIInsightService(OllamaProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .build();
    }

    public boolean isEnabled() {
        return properties.isUsable();
    }

    /**
     * Sends the given source snippet to the local Ollama model and asks for
     * a short list of additional technical-debt findings. Returns an empty
     * list on any failure so the caller can proceed without AI enrichment.
     */
    public List<DebtIssue> reviewFile(String filePath, String sourceCode) {
        if (!isEnabled()) {
            return List.of();
        }
        try {
            String prompt = buildPrompt(filePath, sourceCode);
            String responseText = callOllama(prompt);
            return parseFindings(filePath, responseText);
        } catch (Exception e) {
            log.warn("AI review skipped for {}: {}", filePath, e.getMessage());
            return List.of();
        }
    }

    private String buildPrompt(String filePath, String sourceCode) {
        // Truncate very large files to keep the request reasonably sized.
        String truncated = sourceCode.length() > 12000 ? sourceCode.substring(0, 12000) + "\n// ...truncated..." : sourceCode;
        return "You are a senior Java code reviewer performing a technical-debt audit. " +
                "Review the file below and respond with ONLY a JSON array (no prose, no markdown fences). " +
                "Each element must have exactly these fields: " +
                "\"line\" (integer, best-guess line number or 0), " +
                "\"severity\" (one of LOW, MEDIUM, HIGH, CRITICAL), " +
                "\"description\" (max 2 sentences, what's wrong), " +
                "\"recommendation\" (max 2 sentences, how to fix it). " +
                "Limit to at most 5 of the most important findings. Focus on issues a static linter would miss: " +
                "confusing control flow, poor abstractions, misleading names, risky concurrency, error-handling gaps, " +
                "security concerns, or architectural smells. If the file is genuinely clean, return an empty array []. " +
                "File path: " + filePath + "\n\n```java\n" + truncated + "\n```";
    }

    private String callOllama(String prompt) throws Exception {
        ObjectNode body = objectMapper.createObjectNode();
        body.put("model", properties.getModel());
        body.put("stream", false);
        ArrayNode messages = body.putArray("messages");
        ObjectNode userMessage = messages.addObject();
        userMessage.put("role", "user");
        userMessage.put("content", prompt);
        // Nudge Ollama-supported models to return plain JSON where the backing model allows it.
        body.put("format", "json");

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(properties.getUrl()))
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new IllegalStateException("Ollama API returned HTTP " + response.statusCode() + ": " + response.body());
        }

        // Ollama's /api/chat response shape: { "message": { "role": "assistant", "content": "..." }, ... }
        JsonNode root = objectMapper.readTree(response.body());
        JsonNode content = root.path("message").path("content");
        return content.isMissingNode() ? "" : content.asText();
    }

    private List<DebtIssue> parseFindings(String filePath, String responseText) {
        List<DebtIssue> issues = new ArrayList<>();
        String cleaned = responseText.trim();
        // Defensive: strip accidental markdown fences even though the prompt forbids them.
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.replaceAll("^```(json)?", "").replaceAll("```$", "").trim();
        }
        if (cleaned.isEmpty()) {
            return issues;
        }
        try {
            JsonNode array = objectMapper.readTree(cleaned);
            // Some models wrap the array in an object like {"findings": [...]}; unwrap the first array field found.
            if (!array.isArray()) {
                for (JsonNode child : array) {
                    if (child.isArray()) {
                        array = child;
                        break;
                    }
                }
            }
            if (!array.isArray()) {
                return issues;
            }
            for (JsonNode node : array) {
                IssueSeverity severity;
                try {
                    severity = IssueSeverity.valueOf(node.path("severity").asText("MEDIUM").toUpperCase());
                } catch (IllegalArgumentException ex) {
                    severity = IssueSeverity.MEDIUM;
                }
                DebtIssue issue = new DebtIssue(
                        filePath,
                        null,
                        null,
                        node.path("line").asInt(0),
                        IssueType.AI_SEMANTIC_FINDING,
                        severity,
                        node.path("description").asText("AI reviewer flagged this file."),
                        node.path("recommendation").asText("Review manually."),
                        estimateHoursForSeverity(severity)
                );
                issues.add(issue);
            }
        } catch (Exception e) {
            log.warn("Could not parse AI response as JSON for {}: {}", filePath, e.getMessage());
        }
        return issues;
    }

    private double estimateHoursForSeverity(IssueSeverity severity) {
        return switch (severity) {
            case LOW -> 0.5;
            case MEDIUM -> 1.5;
            case HIGH -> 3.0;
            case CRITICAL -> 6.0;
        };
    }
}
