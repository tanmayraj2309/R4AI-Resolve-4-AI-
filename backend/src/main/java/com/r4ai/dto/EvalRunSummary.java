package com.r4ai.dto;

import java.time.Instant;
import java.util.List;

public record EvalRunSummary(
        Long runId,
        Instant runAt,
        int totalCases,
        int passedCases,
        int passThreshold,
        double averageJudgeScore,
        List<EvalCaseResult> cases
) {
}
