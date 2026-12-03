package com.threads.backend.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderStatus;
import com.threads.backend.entity.PaymentAttemptEntity;
import com.threads.backend.entity.PaymentStatus;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.PaymentAttemptRepository;

class PaymentReconciliationServiceTest {

    private PaymentAttemptRepository repository;
    private PaymentReconciliationService service;

    @BeforeEach
    void setUp() {
        repository = mock(PaymentAttemptRepository.class);
        service = new PaymentReconciliationService(repository);
    }

    private PaymentAttemptEntity attemptNeedingReview() {
        OrderEntity order = mock(OrderEntity.class);
        when(order.getOrderNumber()).thenReturn("THR-1");
        when(order.getStatus()).thenReturn(OrderStatus.PENDING);
        when(order.getPaymentStatus()).thenReturn(PaymentStatus.PENDING);

        PaymentAttemptEntity attempt =
                new PaymentAttemptEntity(order, "cf-1", "SUCCESS");
        attempt.setReconciliationRequired(true);
        return attempt;
    }

    @Test
    void resolveClearsReviewFlagAndRecordsWhoDecided() {
        PaymentAttemptEntity attempt = attemptNeedingReview();
        when(repository.findById(1L)).thenReturn(Optional.of(attempt));
        when(repository.save(any(PaymentAttemptEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.resolvePayment(1L, "admin@example.com", "Refunded in dashboard");

        assertFalse(attempt.isReconciliationRequired());
        assertTrue(attempt.getPaymentMessage().contains("admin@example.com"));
        assertTrue(attempt.getPaymentMessage().contains("Refunded in dashboard"));
    }

    @Test
    void resolveRejectsPaymentThatIsNotWaitingForReview() {
        PaymentAttemptEntity attempt = attemptNeedingReview();
        attempt.setReconciliationRequired(false);
        when(repository.findById(1L)).thenReturn(Optional.of(attempt));

        assertThrows(ConflictException.class,
                () -> service.resolvePayment(1L, "admin@example.com", "x"));
        verify(repository, never()).save(any());
    }

    @Test
    void resolveFailsForUnknownPayment() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> service.resolvePayment(99L, "admin@example.com", "x"));
    }
}
