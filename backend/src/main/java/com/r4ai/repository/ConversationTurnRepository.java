package com.r4ai.repository;

import com.r4ai.model.ConversationTurn;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ConversationTurnRepository extends JpaRepository<ConversationTurn, Long> {
    List<ConversationTurn> findBySessionIdAndUserIdOrderByCreatedAtAscIdAsc(String sessionId, String userId);
    void deleteBySessionIdAndUserId(String sessionId, String userId);
}
