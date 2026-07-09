package com.techdebt.analyzer.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration for the local/self-hosted Ollama AI integration used for
 * semantic code review. See https://ollama.com for server setup - by
 * default this assumes an Ollama server running on localhost:11434.
 */
@Configuration
@ConfigurationProperties(prefix = "ollama.api")
public class OllamaProperties {

    private boolean enabled = true;
    private String url = "http://localhost:11434/api/chat";
    private String model = "llama3.1";
    private int maxFilesPerRun = 8;
    private int timeoutSeconds = 60;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getMaxFilesPerRun() {
        return maxFilesPerRun;
    }

    public void setMaxFilesPerRun(int maxFilesPerRun) {
        this.maxFilesPerRun = maxFilesPerRun;
    }

    public int getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    /** Ollama needs no API key - just the feature flag, since it's a local/self-hosted server. */
    public boolean isUsable() {
        return enabled;
    }
}
