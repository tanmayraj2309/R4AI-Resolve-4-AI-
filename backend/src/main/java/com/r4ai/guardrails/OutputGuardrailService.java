package com.r4ai.guardrails;

import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * Layer 4 output guardrail (Lecture 19).
 * Prevents accidental leakage of API keys or sensitive credentials in model responses.
 */
@Service
public class OutputGuardrailService {

    private static final Pattern SECRET_PATTERN = Pattern.compile("(sk-[A-Za-z0-9_-]{12,}|Bearer\\s+[A-Za-z0-9._-]{16,})");

    public String sanitize(String response) {
        if (response == null) {
            return "";
        }
        return SECRET_PATTERN.matcher(response).replaceAll("[REDACTED_CREDENTIAL]");
    }
}
