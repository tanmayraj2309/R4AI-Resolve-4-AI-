package com.r4ai.dto;

public record EvalCaseResult(
        String caseId,
        String question,
        String answer,
        ExecutionTrace trace,
        boolean deterministicPass,
        String deterministicDetails,
        JudgeScoreResult judgeScore,
        boolean qualityPass,
        boolean overallPass
) {
}
