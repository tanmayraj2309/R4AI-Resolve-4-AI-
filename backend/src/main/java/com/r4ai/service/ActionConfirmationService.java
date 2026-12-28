package com.r4ai.service;

import com.r4ai.model.CustomerOrder;
import com.r4ai.model.OrderStatus;
import com.r4ai.model.PendingAction;
import com.r4ai.repository.CustomerOrderRepository;
import com.r4ai.repository.PendingActionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Enforces explicit backend human-in-the-loop (HITL) approval, ownership, expiration,
 * and idempotent execution for destructive order actions (Lectures 19 &amp; 20).
 */
@Service
public class ActionConfirmationService {

    private final PendingActionRepository pendingActionRepository;
    private final CustomerOrderRepository orderRepository;

    public ActionConfirmationService(
            PendingActionRepository pendingActionRepository,
            CustomerOrderRepository orderRepository) {
        this.pendingActionRepository = pendingActionRepository;
        this.orderRepository = orderRepository;
    }

    public List<PendingAction> listForUser(String userId) {
        return pendingActionRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public PendingAction approve(String actionId, String userId) {
        PendingAction action = pendingActionRepository.findById(actionId)
                .orElseThrow(() -> new IllegalArgumentException("Pending action not found: " + actionId));
        if (!action.getUserId().equals(userId)) {
            throw new SecurityException("User " + userId + " is not authorized to approve action " + actionId);
        }
        // Idempotent guard: already executed returns cleanly without double execution
        if (action.getStatus() == PendingAction.ActionStatus.EXECUTED) {
            return action;
        }
        if (action.getStatus() != PendingAction.ActionStatus.PENDING) {
            throw new IllegalStateException("Action is already " + action.getStatus());
        }
        if (action.getExpiresAt().isBefore(Instant.now())) {
            action.setStatus(PendingAction.ActionStatus.EXPIRED);
            action.setResolvedAt(Instant.now());
            action.setResolutionNote("Confirmation expired before approval.");
            return pendingActionRepository.save(action);
        }

        CustomerOrder order = orderRepository.findById(action.getOrderId())
                .orElseThrow(() -> new IllegalStateException("Associated order missing: " + action.getOrderId()));
        if (!order.getUserId().equals(userId)) {
            throw new SecurityException("Order ownership mismatch.");
        }

        if (action.getActionType() == PendingAction.ActionType.CANCEL_ORDER) {
            if (order.getStatus() != OrderStatus.PROCESSING) {
                throw new IllegalStateException("Order can no longer be cancelled (status=" + order.getStatus() + ").");
            }
            order.setStatus(OrderStatus.CANCELLED);
            action.setResolutionNote("Order " + order.getOrderId() + " cancelled; INR " + order.getAmount() + " refund initiated.");
        } else if (action.getActionType() == PendingAction.ActionType.REFUND_ORDER) {
            if (order.getStatus() != OrderStatus.DELIVERED) {
                throw new IllegalStateException("Order is not eligible for refund (status=" + order.getStatus() + ").");
            }
            order.setStatus(OrderStatus.REFUNDED);
            action.setResolutionNote("Refund of INR " + order.getAmount() + " approved for order " + order.getOrderId() + ".");
        }

        order.setUpdatedAt(Instant.now());
        orderRepository.save(order);

        action.setStatus(PendingAction.ActionStatus.EXECUTED);
        action.setResolvedAt(Instant.now());
        return pendingActionRepository.save(action);
    }

    @Transactional
    public PendingAction reject(String actionId, String userId) {
        PendingAction action = pendingActionRepository.findById(actionId)
                .orElseThrow(() -> new IllegalArgumentException("Pending action not found: " + actionId));
        if (!action.getUserId().equals(userId)) {
            throw new SecurityException("User " + userId + " is not authorized to reject action " + actionId);
        }
        if (action.getStatus() != PendingAction.ActionStatus.PENDING) {
            return action;
        }
        action.setStatus(PendingAction.ActionStatus.REJECTED);
        action.setResolvedAt(Instant.now());
        action.setResolutionNote("Cancelled by user.");
        return pendingActionRepository.save(action);
    }
}
