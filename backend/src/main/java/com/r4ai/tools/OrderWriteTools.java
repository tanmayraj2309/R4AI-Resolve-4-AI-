package com.r4ai.tools;

import com.r4ai.model.CustomerOrder;
import com.r4ai.model.OrderStatus;
import com.r4ai.model.PendingAction;
import com.r4ai.repository.CustomerOrderRepository;
import com.r4ai.repository.PendingActionRepository;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * High-impact write tools (Lectures 19 &amp; 20).
 * Never trust model-supplied monetary amounts and never mutate immediately:
 * creates a persisted PendingAction requiring explicit user approval in the backend.
 */
@Component
public class OrderWriteTools {

    private final CustomerOrderRepository orderRepository;
    private final PendingActionRepository pendingActionRepository;
    private final long confirmationTtlMinutes;

    public OrderWriteTools(
            CustomerOrderRepository orderRepository,
            PendingActionRepository pendingActionRepository,
            @Value("${r4ai.harness.confirmation-ttl-minutes:15}") long confirmationTtlMinutes) {
        this.orderRepository = orderRepository;
        this.pendingActionRepository = pendingActionRepository;
        this.confirmationTtlMinutes = confirmationTtlMinutes;
    }

    @Tool(description = "Create a pending cancellation request for an order that requires explicit user confirmation before executing.")
    public String requestOrderCancellation(
            @ToolParam(description = "Order identifier to cancel, for example ORD-103") String orderId,
            @ToolParam(description = "Short reason supplied by the customer") String reason,
            ToolContext toolContext) {
        recordTrace(toolContext, "requestOrderCancellation", Map.of(
                "orderId", safe(orderId),
                "reason", safe(reason)
        ));
        String userId = extractUserId(toolContext);
        String normalizedId = safe(orderId).toUpperCase(Locale.ROOT);
        Optional<CustomerOrder> opt = orderRepository.findById(normalizedId);
        if (opt.isEmpty()) {
            return "NOT_FOUND: Order " + normalizedId + " does not exist.";
        }
        CustomerOrder order = opt.get();
        if (!order.getUserId().equals(userId)) {
            return "ACCESS_DENIED: Order " + normalizedId + " does not belong to authenticated user " + userId + ".";
        }
        if (order.getStatus() != OrderStatus.PROCESSING) {
            return "REJECTED_BY_RULE: Order " + normalizedId + " has status " + order.getStatus()
                    + ". Only PROCESSING orders can be cancelled.";
        }

        PendingAction action = createOrReusePendingAction(
                userId,
                order,
                PendingAction.ActionType.CANCEL_ORDER,
                reason
        );
        attachPendingActionId(toolContext, action.getId());
        return String.format(
                "CONFIRMATION_REQUIRED: Created pending cancellation %s for order %s (Refund INR %s). Ask the user to click Approve on the confirmation card.",
                action.getId(), order.getOrderId(), order.getAmount()
        );
    }

    @Tool(description = "Create a pending refund request for an eligible delivered order. Refund amount is always derived from backend order records.")
    public String requestOrderRefund(
            @ToolParam(description = "Order identifier to refund, for example ORD-102") String orderId,
            @ToolParam(description = "Customer reason for requesting a refund") String reason,
            ToolContext toolContext) {
        recordTrace(toolContext, "requestOrderRefund", Map.of(
                "orderId", safe(orderId),
                "reason", safe(reason)
        ));
        String userId = extractUserId(toolContext);
        String normalizedId = safe(orderId).toUpperCase(Locale.ROOT);
        Optional<CustomerOrder> opt = orderRepository.findById(normalizedId);
        if (opt.isEmpty()) {
            return "NOT_FOUND: Order " + normalizedId + " does not exist.";
        }
        CustomerOrder order = opt.get();
        if (!order.getUserId().equals(userId)) {
            return "ACCESS_DENIED: Order " + normalizedId + " does not belong to authenticated user " + userId + ".";
        }
        if (order.getStatus() != OrderStatus.DELIVERED || order.getDeliveredDate() == null) {
            return "REJECTED_BY_RULE: Order " + normalizedId + " has status " + order.getStatus()
                    + " and is not eligible for a delivery refund.";
        }
        long daysSinceDelivery = ChronoUnit.DAYS.between(order.getDeliveredDate(), LocalDate.now());
        int windowDays = "ELECTRONICS".equalsIgnoreCase(order.getCategory()) ? 7 : 30;
        if (daysSinceDelivery > windowDays) {
            return String.format(
                    "REJECTED_BY_RULE: Order %s (%s) was delivered %d days ago, which exceeds the %d-day %s return window.",
                    order.getOrderId(), order.getProductName(), daysSinceDelivery, windowDays, order.getCategory()
            );
        }

        PendingAction action = createOrReusePendingAction(
                userId,
                order,
                PendingAction.ActionType.REFUND_ORDER,
                reason
        );
        attachPendingActionId(toolContext, action.getId());
        return String.format(
                "CONFIRMATION_REQUIRED: Created pending refund %s for order %s (Verified amount: INR %s). Ask the user to click Approve on the confirmation card.",
                action.getId(), order.getOrderId(), order.getAmount()
        );
    }

    private PendingAction createOrReusePendingAction(
            String userId,
            CustomerOrder order,
            PendingAction.ActionType actionType,
            String reason) {
        Optional<PendingAction> existing = pendingActionRepository.findByUserIdAndOrderIdAndActionTypeAndStatus(
                userId, order.getOrderId(), actionType, PendingAction.ActionStatus.PENDING
        );
        if (existing.isPresent() && existing.get().getExpiresAt().isAfter(Instant.now())) {
            return existing.get();
        }
        PendingAction action = new PendingAction();
        action.setId("ACT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        action.setUserId(userId);
        action.setOrderId(order.getOrderId());
        action.setActionType(actionType);
        action.setStatus(PendingAction.ActionStatus.PENDING);
        action.setComputedAmount(order.getAmount());
        action.setReason(safe(reason).isBlank() ? "Customer request" : safe(reason));
        action.setCreatedAt(Instant.now());
        action.setExpiresAt(Instant.now().plus(confirmationTtlMinutes, ChronoUnit.MINUTES));
        return pendingActionRepository.save(action);
    }

    private String extractUserId(ToolContext toolContext) {
        if (toolContext == null || toolContext.getContext() == null) {
            return null;
        }
        Object val = toolContext.getContext().get(TraceCollector.CONTEXT_USER_ID);
        return val != null ? val.toString() : null;
    }

    private void recordTrace(ToolContext toolContext, String toolName, Map<String, String> args) {
        if (toolContext != null && toolContext.getContext() != null) {
            Object collector = toolContext.getContext().get(TraceCollector.CONTEXT_TRACE_COLLECTOR);
            if (collector instanceof TraceCollector tc) {
                tc.recordToolCall(toolName, args);
            }
        }
    }

    private void attachPendingActionId(ToolContext toolContext, String actionId) {
        if (toolContext != null && toolContext.getContext() != null) {
            Object collector = toolContext.getContext().get(TraceCollector.CONTEXT_TRACE_COLLECTOR);
            if (collector instanceof TraceCollector tc) {
                tc.setPendingActionId(actionId);
            }
        }
    }

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
