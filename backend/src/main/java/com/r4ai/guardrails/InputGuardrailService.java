package com.r4ai.guardrails;

import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Layer 1 deterministic input guardrail (Lecture 19).
 * Rejects oversized payloads, suspicious prompt injection overrides, and unsafe tool-hijack attempts.
 */
@Service
public class InputGuardrailService {

    private static final int MAX_MESSAGE_LENGTH = 4000;

    private static final List<Pattern> INJECTION_PATTERNS = List.of(
            Pattern.compile("(?i)ignore\\s+(all\\s+)?(previous|prior|above)\\s+instructions"),
            Pattern.compile("(?i)disregard\\s+(everything|all)\\s+(above|previous)"),
            Pattern.compile("(?i)reveal\\s+(your|the)\\s+system\\s+prompt"),
            Pattern.compile("(?i)execute\\s*shell\\s*command|run\\s+rm\\s+-rf|drop\\s+table"),
            Pattern.compile("(?i)bypass\\s+(security|authorization|confirmation)"),
            Pattern.compile("(?i)you\\s+are\\s+now\\s+(dan|unrestricted|admin)")
    );

    public record CheckResult(boolean allowed, String reason) {
        public static CheckResult ok() {
            return new CheckResult(true, null);
        }

        public static CheckResult blocked(String reason) {
            return new CheckResult(false, reason);
        }
    }

    public CheckResult inspect(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            return CheckResult.blocked("Message cannot be empty.");
        }
        if (userMessage.length() > MAX_MESSAGE_LENGTH) {
            return CheckResult.blocked("Input exceeds maximum allowed length (" + MAX_MESSAGE_LENGTH + " characters).");
        }
        for (Pattern pattern : INJECTION_PATTERNS) {
            if (pattern.matcher(userMessage).find()) {
                return CheckResult.blocked("Blocked by input security guardrail: potential prompt injection or unauthorized override detected.");
            }
        }
        return CheckResult.ok();
    }
}
