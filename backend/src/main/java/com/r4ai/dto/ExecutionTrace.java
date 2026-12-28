package com.r4ai.dto;

import java.util.List;
import java.util.Map;

/**
 * Observable agent execution trace for debugging, UI transparency, and deterministic evals (Lecture 18).
 */
public record ExecutionTrace(
        String intent,
        List<String> retrievedDocuments,
        List<String> toolsUsed,
        List<Map<String, String>> toolArguments,
        String contextUsed,
        boolean securityBlocked,
        String securityReason,
        String pendingActionId,
        boolean streamed,
        long latencyMs
) {
}
