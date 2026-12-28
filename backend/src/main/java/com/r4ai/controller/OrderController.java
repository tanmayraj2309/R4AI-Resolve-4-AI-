package com.r4ai.controller;

import com.r4ai.model.CustomerOrder;
import com.r4ai.model.PendingAction;
import com.r4ai.repository.CustomerOrderRepository;
import com.r4ai.service.ActionConfirmationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class OrderController {

    private final CustomerOrderRepository orderRepository;
    private final ActionConfirmationService confirmationService;

    public OrderController(
            CustomerOrderRepository orderRepository,
            ActionConfirmationService confirmationService) {
        this.orderRepository = orderRepository;
        this.confirmationService = confirmationService;
    }

    @GetMapping("/orders")
    public List<CustomerOrder> listOrders(@RequestParam(value = "userId", required = false) String userId) {
        if (userId != null && !userId.isBlank()) {
            return orderRepository.findByUserIdOrderByOrderDateDesc(userId.trim());
        }
        return orderRepository.findAll();
    }

    @GetMapping("/actions")
    public List<PendingAction> listActions(@RequestParam(value = "userId", defaultValue = "USER-17") String userId) {
        return confirmationService.listForUser(userId);
    }

    @PostMapping("/actions/{actionId}/approve")
    public PendingAction approveAction(
            @PathVariable String actionId,
            @RequestParam(value = "userId", defaultValue = "USER-17") String userId) {
        return confirmationService.approve(actionId, userId);
    }

    @PostMapping("/actions/{actionId}/reject")
    public PendingAction rejectAction(
            @PathVariable String actionId,
            @RequestParam(value = "userId", defaultValue = "USER-17") String userId) {
        return confirmationService.reject(actionId, userId);
    }
}
