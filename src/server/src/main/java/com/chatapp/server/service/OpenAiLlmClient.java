package com.chatapp.server.service;

import com.chatapp.common.protocol.JsonCodec;
import com.chatapp.server.config.LlmProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Calls POST {llm.base-url}/chat/completions, which Gemini, Groq and OpenAI all accept. */
@Component
public class OpenAiLlmClient implements LlmClient {
    private final LlmProperties llm;
    private final HttpClient http;

    public OpenAiLlmClient(LlmProperties llm) {
        this.llm = llm;
        this.http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(llm.timeoutMs())).build();
    }

    @Override
    public String complete(String instruction, String input) {
        if (!llm.configured()) {
            throw new Unavailable("llm.base-url, llm.api-key and llm.model are not configured", null);
        }
        byte[] body = JsonCodec.encode(Map.of("model", llm.model(), "messages", List.of(
                Map.of("role", "system", "content", instruction),
                Map.of("role", "user", "content", input))));
        HttpRequest request = HttpRequest.newBuilder(URI.create(llm.baseUrl().replaceAll("/+$", "") + "/chat/completions"))
                .timeout(Duration.ofMillis(llm.timeoutMs()))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + llm.apiKey())
                .POST(HttpRequest.BodyPublishers.ofByteArray(body))
                .build();
        try {
            HttpResponse<byte[]> response = http.send(request, HttpResponse.BodyHandlers.ofByteArray());
            if (response.statusCode() / 100 != 2) {
                throw new Unavailable("LLM returned HTTP " + response.statusCode(), null);
            }
            JsonNode content = JsonCodec.readJson(response.body()).at("/choices/0/message/content");
            if (!content.isTextual() || content.textValue().isBlank()) {
                throw new Unavailable("LLM returned no text", null);
            }
            return content.textValue().strip();
        } catch (IOException exception) {
            throw new Unavailable("LLM request failed", exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new Unavailable("LLM request was interrupted", exception);
        }
    }
}
