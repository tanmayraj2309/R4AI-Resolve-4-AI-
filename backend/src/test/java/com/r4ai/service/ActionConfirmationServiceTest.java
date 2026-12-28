package com.r4ai.service;

import com.r4ai.model.CustomerOrder;
import com.r4ai.model.OrderStatus;
import com.r4ai.model.PendingAction;
import com.r4ai.repository.CustomerOrderRepository;
import com.r4ai.repository.PendingActionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ActionConfirmationServiceTest {

    @Test
    void rejectsApprovalFromDifferentUser() {
        PendingActionRepository actionRepo = mock(PendingActionRepository.class);
        CustomerOrderRepository orderRepo = mock(CustomerOrderRepository.class);
        ActionConfirmationService service = new ActionConfirmationService(actionRepo, orderRepo);

        PendingAction action = new PendingAction();
        action.setId("ACT-123");
        action.setUserId("USER-24");
        action.setOrderId("ORD-999");
        action.setActionType(PendingAction.ActionType.CANCEL_ORDER);
        action.setStatus(PendingAction.ActionStatus.PENDING);
        action.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));

        when(actionRepo.findById("ACT-123")).thenReturn(Optional.of(action));

        assertThatThrownBy(() -> service.approve("ACT-123", "USER-17"))
                .isInstanceOf(SecurityException.class);
    }

    @Test
    void executesCancellationOnceForOwningUser() {
        PendingActionRepository actionRepo = mock(PendingActionRepository.class);
        CustomerOrderRepository orderRepo = mock(CustomerOrderRepository.class);
        ActionConfirmationService service = new ActionConfirmationService(actionRepo, orderRepo);

        PendingAction action = new PendingAction();
        action.setId("ACT-103");
        action.setUserId("USER-17");
        action.setOrderId("ORD-103");
        action.setActionType(PendingAction.ActionType.CANCEL_ORDER);
        action.setStatus(PendingAction.ActionStatus.PENDING);
        action.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));

        CustomerOrder order = new CustomerOrder(
                "ORD-103", "USER-17", "Mechanical Keyboard", "ELECTRONICS",
                new BigDecimal("6499.00"), OrderStatus.PROCESSING, LocalDate.now(), null, LocalDate.now().plusDays(4), "PENDING"
        );

        when(actionRepo.findById("ACT-103")).thenReturn(Optional.of(action));
        when(orderRepo.findById("ORD-103")).thenReturn(Optional.of(order));
        when(actionRepo.save(any(PendingAction.class))).thenAnswer(inv -> inv.getArgument(0));

        PendingAction executed = service.approve("ACT-103", "USER-17");
        assertThat(executed.getStatus()).isEqualTo(PendingAction.ActionStatus.EXECUTED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
    }
}
