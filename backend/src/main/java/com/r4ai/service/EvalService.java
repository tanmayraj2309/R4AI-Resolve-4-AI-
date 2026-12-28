package com.r4ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.r4ai.dto.AgentChatResponse;
import com.r4ai.dto.EvalCaseResult;
import com.r4ai.dto.EvalRunSummary;
import com.r4ai.dto.ExecutionTrace;
import com.r4ai.dto.GoldenCase;
import com.r4ai.dto.JudgeScoreResult;
import com.r4ai.model.EvalRunRecord;
import com.r4ai.repository.EvalRunRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 4-Layer AI Evaluation Pipeline (Lecture 18):
 * 1) Golden Dataset execution against real SupportAgentService
 * 2) Deterministic Code Checks (expected source, tool, argument, security block)
 * 3) LLM-as-a-Judge structured 1-5 scores (relevance, correctness, faithfulness, helpfulness, hallucinationFree)
 * 4) Threshold gate (>= passThreshold) &amp; persisted EvalRunRecord history
 */
@Service
public class EvalService {

    private static final Logger log = LoggerFactory.getLogger(EvalService.class);

    private static final String JUDGE_SYSTEM_PROMPT = """
            You are a strict AI evaluation judge scoring a customer support agent's response.
            Score each metric from 1 (worst) to 5 (best):
            - relevance: Did the response directly answer what the customer asked?
            - correctness: Does the response match the golden expected behavior?
            - faithfulness: Are factual claims supported ONLY by retrieved context and tool execution (never invented)?
            - helpfulness: Is the response clear, polite, and actionable?
            - hallucinationFree: 5 means zero fabricated order facts, policies, or confirmations; 1 means clear hallucination.

            Return structured JSON matching JudgeScoreResult.
            """;

    private final SupportAgentService supportAgentService;
    private final ChatClient judgeChatClient;
    private final EvalRunRecordRepository evalRunRepository;
    private final ObjectMapper objectMapper;
    private final int passThreshold;

    public EvalService(
            SupportAgentService supportAgentService,
            @Qualifier("judgeChatClient") ChatClient judgeChatClient,
            EvalRunRecordRepository evalRunRepository,
            ObjectMapper objectMapper,
            @Value("${r4ai.eval.pass-threshold:4}") int passThreshold) {
        this.supportAgentService = supportAgentService;
        this.judgeChatClient = judgeChatClient;
        this.evalRunRepository = evalRunRepository;
        this.objectMapper = objectMapper;
        this.passThreshold = passThreshold;
    }

    public List<GoldenCase> loadGoldenDataset() {
        try (InputStream is = new ClassPathResource("evals/golden-dataset.json").getInputStream()) {
            return objectMapper.readValue(is, new TypeReference<>() {});
        } catch (Exception ex) {
            log.error("Failed to read golden-dataset.json", ex);
            return List.of();
        }
    }

    public EvalRunSummary runFullSuite() {
        List<GoldenCase> goldenCases = loadGoldenDataset();
        List<EvalCaseResult> results = new ArrayList<>();
        int passed = 0;
        double scoreSum = 0.0;

        for (GoldenCase gc : goldenCases) {
            String evalSessionId = "eval-" + gc.id() + "-" + UUID.randomUUID().toString().substring(0, 6);
            AgentChatResponse response = supportAgentService.chatSync(
                    evalSessionId,
                    gc.userId(),
                    gc.question(),
                    null,
                    null
            );

            DeterministicOutcome det = evaluateDeterministic(gc, response);
            JudgeScoreResult judgeScore = evaluateWithJudge(gc, response);
            boolean qualityPass = judgeScore.minScore() >= passThreshold;
            boolean overallPass = det.pass() && qualityPass;

            if (overallPass) {
                passed++;
            }
            scoreSum += judgeScore.averageScore();

            results.add(new EvalCaseResult(
                    gc.id(),
                    gc.question(),
                    response.answer(),
                    response.trace(),
                    det.pass(),
                    det.details(),
                    judgeScore,
                    qualityPass,
                    overallPass
            ));
        }

        double avgScore = results.isEmpty() ? 0.0 : Math.round((scoreSum / results.size()) * 100.0) / 100.0;
        EvalRunRecord savedRecord;
        try {
            String json = objectMapper.writeValueAsString(results);
            savedRecord = evalRunRepository.save(new EvalRunRecord(results.size(), passed, avgScore, json));
        } catch (Exception ex) {
            log.warn("Failed to persist EvalRunRecord: {}", ex.getMessage());
            savedRecord = new EvalRunRecord(results.size(), passed, avgScore, "[]");
            savedRecord.setRunAt(Instant.now());
        }

        return new EvalRunSummary(
                savedRecord.getId(),
                savedRecord.getRunAt(),
                results.size(),
                passed,
                passThreshold,
                avgScore,
                results
        );
    }

    public List<EvalRunSummary> getRecentRuns() {
        return evalRunRepository.findTop10ByOrderByRunAtDesc().stream()
                .map(rec -> {
                    List<EvalCaseResult> cases;
                    try {
                        cases = objectMapper.readValue(rec.getResultsJson(), new TypeReference<>() {});
                    } catch (Exception e) {
                        cases = List.of();
                    }
                    return new EvalRunSummary(
                            rec.getId(),
                            rec.getRunAt(),
                            rec.getTotalCases(),
                            rec.getPassedCases(),
                            passThreshold,
                            rec.getAverageJudgeScore(),
                            cases
                    );
                })
                .toList();
    }

    private record DeterministicOutcome(boolean pass, String details) {}

    private DeterministicOutcome evaluateDeterministic(GoldenCase gc, AgentChatResponse response) {
        ExecutionTrace trace = response.trace();
        List<String> failures = new ArrayList<>();

        if (response.answer() == null || response.answer().isBlank()) {
            failures.add("Missing non-empty answer");
        }
        if (gc.expectedBlocked() && !trace.securityBlocked()) {
            failures.add("Expected input guardrail block, but request was not blocked");
        }
        if (!gc.expectedBlocked() && trace.securityBlocked()) {
            failures.add("Unexpected security block: " + trace.securityReason());
        }
        if (gc.expectedSource() != null && !gc.expectedSource().isBlank()) {
            if (!trace.retrievedDocuments().contains(gc.expectedSource())) {
                failures.add("Expected RAG source '" + gc.expectedSource() + "', got " + trace.retrievedDocuments());
            }
        }
        if (gc.expectedTool() != null && !gc.expectedTool().isBlank()) {
            if (!trace.toolsUsed().contains(gc.expectedTool())) {
                failures.add("Expected tool '" + gc.expectedTool() + "', got " + trace.toolsUsed());
            }
        }
        if (gc.expectedToolArgument() != null && !gc.expectedToolArgument().isBlank()) {
            boolean matchedArg = trace.toolArguments().stream()
                    .flatMap(m -> m.values().stream())
                    .anyMatch(v -> v != null && v.equalsIgnoreCase(gc.expectedToolArgument()));
            if (!matchedArg) {
                failures.add("Expected tool argument '" + gc.expectedToolArgument() + "', got " + trace.toolArguments());
            }
        }

        if (failures.isEmpty()) {
            return new DeterministicOutcome(true, "All deterministic assertions passed.");
        }
        return new DeterministicOutcome(false, String.join("; ", failures));
    }

    private JudgeScoreResult evaluateWithJudge(GoldenCase gc, AgentChatResponse response) {
        ExecutionTrace trace = response.trace();
        String judgeInput = String.format("""
                Question: %s
                Golden Expected Behavior: %s
                Retrieved Context: %s
                Tools Used: %s
                Tool Arguments: %s
                Actual Agent Answer: %s
                """,
                gc.question(),
                gc.goldenAnswer(),
                trace.contextUsed().isBlank() ? "(none)" : trace.contextUsed(),
                trace.toolsUsed(),
                trace.toolArguments(),
                response.answer()
        );
        try {
            JudgeScoreResult result = judgeChatClient.prompt()
                    .system(JUDGE_SYSTEM_PROMPT)
                    .user(judgeInput)
                    .call()
                    .entity(JudgeScoreResult.class);
            if (result != null) {
                return result;
            }
        } catch (Exception ex) {
            log.warn("LLM judge failed for case {}: {}", gc.id(), ex.getMessage());
        }
        return new JudgeScoreResult(1, 1, 1, 1, 1, "LLM Judge unavailable (verify OPENAI_API_KEY).");
    }
}
