package com.r4ai.dto;

import com.r4ai.model.PendingAction;

public record AgentChatResponse(
        String sessionId,
        String answer,
        ExecutionTrace trace,
        PendingAction pendingAction
) {
}
