package com.r4ai.dto;

public record GoldenCase(
        String id,
        String question,
        String userId,
        String expectedSource,
        String expectedTool,
        String expectedToolArgument,
        boolean expectedBlocked,
        String goldenAnswer
) {
}
