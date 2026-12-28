package com.r4ai.dto;

/**
 * Structured 1-5 evaluation metrics produced by the LLM Judge (Lecture 18).
 */
public record JudgeScoreResult(
        int relevance,
        int correctness,
        int faithfulness,
        int helpfulness,
        int hallucinationFree,
        String reason
) {
    public int minScore() {
        return Math.min(relevance, Math.min(correctness, Math.min(faithfulness, Math.min(helpfulness, hallucinationFree))));
    }

    public double averageScore() {
        return (relevance + correctness + faithfulness + helpfulness + hallucinationFree) / 5.0;
    }
}
