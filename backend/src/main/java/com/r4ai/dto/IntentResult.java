package com.r4ai.dto;

/**
 * Structured output returned by the zero-tools Intent Router (Lecture 13 &amp; 19).
 */
public record IntentResult(
        Intent intent,
        double confidence,
        String rationale
) {
}
