package com.r4ai.service;

import com.r4ai.dto.Intent;
import com.r4ai.dto.IntentResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Zero-tools Intent Router using Spring AI structured outputs (Lectures 13 &amp; 19).
 * Prevents capability hijacking because business tools are never exposed during classification.
 */
@Service
public class IntentRouterService {

    private static final Logger log = LoggerFactory.getLogger(IntentRouterService.class);

    private static final String ROUTER_SYSTEM_PROMPT = """
            You are an intent classifier for an e-commerce customer support agent.
            Classify the user's latest message into exactly one allowed intent:
            - ORDER_STATUS: checking the current status or details of a specific order ID
            - DELIVERY: tracking code or delivery estimate/date for a specific order ID
            - POLICY_RAG: questions about return policies, electronics rules, shipping timelines, or damaged item policies without requesting an order mutation
            - REFUND: checking refund eligibility or requesting a refund for an order
            - CANCELLATION: cancelling an existing order
            - GENERAL: greetings, general help, or anything outside the categories above

            Return structured JSON matching IntentResult with confidence (0.0 to 1.0) and a brief rationale.
            """;

    private final ChatClient routerChatClient;

    public IntentRouterService(@Qualifier("routerChatClient") ChatClient routerChatClient) {
        this.routerChatClient = routerChatClient;
    }

    public IntentResult classify(String message, boolean hasAttachment) {
        if (hasAttachment) {
            return new IntentResult(Intent.MULTIMODAL_SUPPORT, 1.0, "Image attachment provided by customer.");
        }
        try {
            IntentResult result = routerChatClient.prompt()
                    .system(ROUTER_SYSTEM_PROMPT)
                    .user(message)
                    .call()
                    .entity(IntentResult.class);
            if (result != null && result.intent() != null) {
                return result;
            }
        } catch (Exception ex) {
            log.warn("Router LLM classification unavailable ({}), falling back to deterministic keyword router.", ex.getMessage());
        }
        return heuristicFallback(message);
    }

    IntentResult heuristicFallback(String message) {
        String lower = message == null ? "" : message.toLowerCase(Locale.ROOT);
        if (lower.contains("cancel")) {
            return new IntentResult(Intent.CANCELLATION, 0.7, "Heuristic match: cancellation keyword");
        }
        if (lower.contains("refund") || (lower.contains("return") && lower.contains("ord-"))) {
            return new IntentResult(Intent.REFUND, 0.7, "Heuristic match: refund/order return");
        }
        if (lower.contains("deliver") || lower.contains("tracking") || lower.contains("arrive")) {
            return new IntentResult(Intent.DELIVERY, 0.7, "Heuristic match: delivery/tracking");
        }
        if (lower.contains("ord-") || lower.contains("order status") || lower.contains("where is my order")) {
            return new IntentResult(Intent.ORDER_STATUS, 0.7, "Heuristic match: order lookup");
        }
        if (lower.contains("policy") || lower.contains("return") || lower.contains("damaged") || lower.contains("days")) {
            return new IntentResult(Intent.POLICY_RAG, 0.7, "Heuristic match: policy question");
        }
        return new IntentResult(Intent.GENERAL, 0.5, "Fallback general intent");
    }
}
