package com.r4ai.repository;

import com.r4ai.model.PendingAction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PendingActionRepository extends JpaRepository<PendingAction, String> {
    List<PendingAction> findByUserIdOrderByCreatedAtDesc(String userId);
    Optional<PendingAction> findByUserIdAndOrderIdAndActionTypeAndStatus(
            String userId,
            String orderId,
            PendingAction.ActionType actionType,
            PendingAction.ActionStatus status);
}
