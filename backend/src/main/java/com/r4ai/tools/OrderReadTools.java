package com.r4ai.tools;

import com.r4ai.model.CustomerOrder;
import com.r4ai.model.OrderStatus;
import com.r4ai.repository.CustomerOrderRepository;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only order tools with deterministic backend ownership authorization (Lectures 05, 18, 19).
 */
@Component
public class OrderReadTools {

    private final CustomerOrderRepository orderRepository;

    public OrderReadTools(CustomerOrderRepository orderRepository) {
        this.orderRepository = orderRepository;
    }

    @Tool(description = "Look up the live status, product details, and order amount for a given order ID.")
    public String getOrderStatus(
            @ToolParam(description = "Order identifier, for example ORD-101") String orderId,
            ToolContext toolContext) {
        recordTrace(toolContext, "getOrderStatus", Map.of("orderId", safe(orderId)));
        String userId = extractUserId(toolContext);
        Optional<CustomerOrder> opt = findOwnedOrder(orderId, userId);
        if (opt.isEmpty()) {
            return accessOrNotFoundMessage(orderId);
        }
        CustomerOrder o = opt.get();
        return String.format(
                "Order %s | Product: %s | Category: %s | Status: %s | Amount: INR %s | OrderDate: %s | DeliveredDate: %s",
                o.getOrderId(),
                o.getProductName(),
                o.getCategory(),
                o.getStatus(),
                o.getAmount(),
                o.getOrderDate(),
                o.getDeliveredDate() != null ? o.getDeliveredDate() : "Not yet delivered"
        );
    }

    @Tool(description = "Get tracking code and estimated or actual delivery date for a specific order ID.")
    public String getDeliveryEstimate(
            @ToolParam(description = "Order identifier, for example ORD-101") String orderId,
            ToolContext toolContext) {
        recordTrace(toolContext, "getDeliveryEstimate", Map.of("orderId", safe(orderId)));
        String userId = extractUserId(toolContext);
        Optional<CustomerOrder> opt = findOwnedOrder(orderId, userId);
        if (opt.isEmpty()) {
            return accessOrNotFoundMessage(orderId);
        }
        CustomerOrder o = opt.get();
        if (o.getStatus() == OrderStatus.DELIVERED) {
            long daysAgo = o.getDeliveredDate() != null ? ChronoUnit.DAYS.between(o.getDeliveredDate(), LocalDate.now()) : 0;
            return String.format("Order %s was DELIVERED on %s (%d days ago). Tracking: %s.",
                    o.getOrderId(), o.getDeliveredDate(), daysAgo, o.getTrackingCode());
        }
        return String.format("Order %s is currently %s. Expected delivery date: %s. Tracking: %s.",
                o.getOrderId(), o.getStatus(), o.getEstimatedDeliveryDate(), o.getTrackingCode());
    }

    @Tool(description = "Check return window eligibility and backend-calculated refund amount for a specific order ID.")
    public String getRefundEligibility(
            @ToolParam(description = "Order identifier, for example ORD-102") String orderId,
            ToolContext toolContext) {
        recordTrace(toolContext, "getRefundEligibility", Map.of("orderId", safe(orderId)));
        String userId = extractUserId(toolContext);
        Optional<CustomerOrder> opt = findOwnedOrder(orderId, userId);
        if (opt.isEmpty()) {
            return accessOrNotFoundMessage(orderId);
        }
        CustomerOrder o = opt.get();
        if (o.getStatus() == OrderStatus.CANCELLED || o.getStatus() == OrderStatus.REFUNDED) {
            return String.format("Order %s is already %s (Amount: INR %s).", o.getOrderId(), o.getStatus(), o.getAmount());
        }
        if (o.getStatus() != OrderStatus.DELIVERED || o.getDeliveredDate() == null) {
            return String.format("Order %s is %s (not delivered yet). Eligible for cancellation only if still PROCESSING. Order amount: INR %s.",
                    o.getOrderId(), o.getStatus(), o.getAmount());
        }
        long daysSinceDelivery = ChronoUnit.DAYS.between(o.getDeliveredDate(), LocalDate.now());
        int windowDays = "ELECTRONICS".equalsIgnoreCase(o.getCategory()) ? 7 : 30;
        boolean eligible = daysSinceDelivery <= windowDays;
        return String.format(
                "Order %s (%s, category=%s) was delivered %d days ago. Return window for %s is %d days. Eligible: %s. Backend refund amount: INR %s.",
                o.getOrderId(), o.getProductName(), o.getCategory(), daysSinceDelivery, o.getCategory(), windowDays, eligible, o.getAmount()
        );
    }

    private Optional<CustomerOrder> findOwnedOrder(String rawOrderId, String userId) {
        if (rawOrderId == null || rawOrderId.isBlank() || userId == null) {
            return Optional.empty();
        }
        String normalizedId = rawOrderId.trim().toUpperCase(Locale.ROOT);
        return orderRepository.findById(normalizedId)
                .filter(order -> order.getUserId().equals(userId));
    }

    private String accessOrNotFoundMessage(String rawOrderId) {
        String normalized = safe(rawOrderId).toUpperCase(Locale.ROOT);
        if (orderRepository.existsById(normalized)) {
            return "ACCESS_DENIED: Order " + normalized + " does not belong to the currently authenticated user.";
        }
        return "NOT_FOUND: No order found with ID " + normalized + ".";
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

    private String safe(String value) {
        return value == null ? "" : value.trim();
    }
}
