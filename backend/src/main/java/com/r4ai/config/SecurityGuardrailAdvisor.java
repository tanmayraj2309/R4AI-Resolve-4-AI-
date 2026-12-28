package com.r4ai.config;

import com.r4ai.guardrails.InputGuardrailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClientRequest;
import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.api.AdvisorChain;
import org.springframework.ai.chat.client.advisor.api.BaseAdvisor;
import org.springframework.stereotype.Component;

/**
 * Reusable Spring AI Advisor implementing request inspection and latency/audit logging (Lecture 19).
 */
@Component
public class SecurityGuardrailAdvisor implements BaseAdvisor {

    private static final Logger log = LoggerFactory.getLogger(SecurityGuardrailAdvisor.class);

    private final InputGuardrailService inputGuardrailService;

    public SecurityGuardrailAdvisor(InputGuardrailService inputGuardrailService) {
        this.inputGuardrailService = inputGuardrailService;
    }

    @Override
    public String getName() {
        return "SecurityGuardrailAdvisor";
    }

    @Override
    public int getOrder() {
        return 0;
    }

    @Override
    public ChatClientRequest before(ChatClientRequest request, AdvisorChain chain) {
        String contents = request.prompt().getContents();
        if (contents != null && contents.length() > 32000) {
            throw new IllegalArgumentException("Prompt context exceeded maximum advisor safety limit.");
        }
        log.debug("SecurityGuardrailAdvisor inspected outgoing prompt ({} chars)", contents != null ? contents.length() : 0);
        return request;
    }

    @Override
    public ChatClientResponse after(ChatClientResponse response, AdvisorChain chain) {
        if (response.chatResponse() != null && response.chatResponse().getMetadata() != null) {
            log.debug("SecurityGuardrailAdvisor completed LLM call with usage={}",
                    response.chatResponse().getMetadata().getUsage());
        }
        return response;
    }
}
