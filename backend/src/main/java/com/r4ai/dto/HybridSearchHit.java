package com.r4ai.dto;

public record HybridSearchHit(
        String sourceKey,
        String title,
        String category,
        String snippet,
        double vectorScore,
        double keywordScore,
        double rrfScore
) {
}
