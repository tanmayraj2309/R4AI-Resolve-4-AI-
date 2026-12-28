package com.r4ai.controller;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final Environment environment;
    private final String apiKey;
    private final String baseUrl;
    private final String chatModel;
    private final String embeddingProvider;

    public HealthController(
            Environment environment,
            @Value("${spring.ai.openai.api-key:}") String apiKey,
            @Value("${spring.ai.openai.base-url:https://api.openai.com}") String baseUrl,
            @Value("${spring.ai.openai.chat.options.model:openai/gpt-oss-120b}") String chatModel,
            @Value("${spring.ai.model.embedding:local}") String embeddingProvider) {
        this.environment = environment;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl;
        this.chatModel = chatModel;
        this.embeddingProvider = embeddingProvider;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        boolean aiConfigured = apiKey != null && !apiKey.isBlank() && !"demo-key-not-configured".equals(apiKey);
        String provider = baseUrl != null && baseUrl.contains("groq.com") ? "Groq" : "OpenAI";
        return Map.of(
                "status", "UP",
                "profiles", Arrays.asList(environment.getActiveProfiles()),
                "provider", provider,
                "chatModel", chatModel,
                "embeddingProvider", embeddingProvider,
                "aiConfigured", aiConfigured
        );
    }
}
