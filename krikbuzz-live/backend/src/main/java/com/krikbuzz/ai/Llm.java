package com.krikbuzz.ai;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

@Service
public class Llm {
    private final ObjectMapper json;
    private final RestClient http;
    @Value("${app.gemini.key}") String key;
    @Value("${app.gemini.model}") String model;

    public Llm(ObjectMapper json) {
        this.json = json;
        var factory = new JdkClientHttpRequestFactory(
            HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(8));
        this.http = RestClient.builder().requestFactory(factory).build();
    }

    /** Empty when there is no key or the call fails, so every caller needs a fallback. */
    public Optional<String> ask(String prompt) {
        if (key.isBlank()) return Optional.empty();
        try {
            String body = json.writeValueAsString(
                Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))));
            String reply = http.post()
                .uri("https://generativelanguage.googleapis.com/v1beta/models/{m}:generateContent", model)
                .header("x-goog-api-key", key).contentType(MediaType.APPLICATION_JSON)
                .body(body).retrieve().body(String.class);
            String text = json.readTree(reply).path("candidates").path(0)
                .path("content").path("parts").path(0).path("text").asString("").trim();
            return text.isEmpty() ? Optional.empty() : Optional.of(text);
        } catch (Exception e) {
            org.slf4j.LoggerFactory.getLogger(Llm.class).warn("LLM call failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
