package com.r4ai.config;

import com.r4ai.rag.LocalSemanticEmbeddingModel;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configures dedicated ChatClients (Main Support Agent, No-Tools Router, LLM Judge)
 * and provides SimpleVectorStore for zero-setup H2 local development (pgvector profile uses PgVectorStore).
 */
@Configuration
public class AiConfig {

    @Bean
    public ChatClient supportChatClient(ChatClient.Builder builder, SecurityGuardrailAdvisor securityAdvisor) {
        return builder
                .defaultAdvisors(securityAdvisor)
                .build();
    }

    @Bean
    public ChatClient routerChatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    @Bean
    public ChatClient judgeChatClient(ChatClient.Builder builder) {
        return builder.build();
    }

    @Bean
    @ConditionalOnMissingBean(EmbeddingModel.class)
    public EmbeddingModel localSemanticEmbeddingModel() {
        return new LocalSemanticEmbeddingModel();
    }

    @Bean
    @Profile("!pgvector")
    @ConditionalOnMissingBean(VectorStore.class)
    public VectorStore simpleVectorStore(EmbeddingModel embeddingModel) {
        return SimpleVectorStore.builder(embeddingModel).build();
    }

    @Bean
    public WebMvcConfigurer corsConfigurer(@Value("${r4ai.cors.allowed-origins}") String[] allowedOrigins) {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/api/**")
                        .allowedOrigins(allowedOrigins)
                        .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                        .allowedHeaders("*");
            }
        };
    }
}
