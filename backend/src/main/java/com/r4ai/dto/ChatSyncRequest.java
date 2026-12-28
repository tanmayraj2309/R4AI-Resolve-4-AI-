package com.r4ai.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatSyncRequest(
        @NotBlank String message,
        String sessionId,
        String userId
) {
}
