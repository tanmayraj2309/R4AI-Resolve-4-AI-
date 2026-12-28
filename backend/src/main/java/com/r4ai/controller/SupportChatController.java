package com.r4ai.controller;

import com.r4ai.dto.AgentChatResponse;
import com.r4ai.dto.ChatSyncRequest;
import com.r4ai.model.ConversationTurn;
import com.r4ai.repository.ConversationTurnRepository;
import com.r4ai.service.SupportAgentService;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/chat")
public class SupportChatController {

    private final SupportAgentService supportAgentService;
    private final ConversationTurnRepository turnRepository;

    public SupportChatController(
            SupportAgentService supportAgentService,
            ConversationTurnRepository turnRepository) {
        this.supportAgentService = supportAgentService;
        this.turnRepository = turnRepository;
    }

    @PostMapping
    public AgentChatResponse chatSync(@Valid @RequestBody ChatSyncRequest request) {
        return supportAgentService.chatSync(
                request.sessionId(),
                request.userId(),
                request.message(),
                null,
                null
        );
    }

    @PostMapping(value = "/stream", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(
            @RequestParam("message") String message,
            @RequestParam(value = "sessionId", defaultValue = "default") String sessionId,
            @RequestParam(value = "userId", defaultValue = "USER-17") String userId,
            @RequestParam(value = "image", required = false) MultipartFile image) throws IOException {
        byte[] imageBytes = (image != null && !image.isEmpty()) ? image.getBytes() : null;
        String mimeType = (image != null && !image.isEmpty()) ? image.getContentType() : null;
        return supportAgentService.chatStream(sessionId, userId, message, imageBytes, mimeType);
    }

    @GetMapping("/history/{sessionId}")
    public List<ConversationTurn> getHistory(
            @PathVariable String sessionId,
            @RequestParam(value = "userId", defaultValue = "USER-17") String userId) {
        return supportAgentService.getHistory(sessionId, userId);
    }

    @DeleteMapping("/history/{sessionId}")
    @Transactional
    public void clearHistory(
            @PathVariable String sessionId,
            @RequestParam(value = "userId", defaultValue = "USER-17") String userId) {
        turnRepository.deleteBySessionIdAndUserId(sessionId, userId);
    }
}
