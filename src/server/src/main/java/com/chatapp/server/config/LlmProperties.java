package com.chatapp.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** OpenAI-compatible chat completions endpoint (Q4); the API key stays only in the local config.properties. */
@ConfigurationProperties("llm")
public record LlmProperties(String baseUrl, String apiKey, String model, @DefaultValue("15000") int timeoutMs) {
    public boolean configured() {
        return baseUrl != null && !baseUrl.isBlank() && apiKey != null && !apiKey.isBlank()
                && model != null && !model.isBlank();
    }
}
