package com.r4ai.dto;

import jakarta.validation.constraints.NotBlank;

public record PolicyCreateRequest(
        @NotBlank String sourceKey,
        @NotBlank String title,
        @NotBlank String category,
        @NotBlank String content
) {
}
