package com.threads.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.threads.backend.entity.PaymentAttemptEntity;

// A captured payment that still needs an admin to decide what to do (fulfil or refund).
public record PaymentReconciliationResponseDTO(
        Long attemptId,
        String orderNumber,
        String orderStatus,
        String orderPaymentStatus,
        String cfPaymentId,
        String paymentStatus,
        BigDecimal paymentAmount,
        String paymentMessage,
        LocalDateTime createdAt) {

    public static PaymentReconciliationResponseDTO fromEntity(
            PaymentAttemptEntity attempt) {

        return new PaymentReconciliationResponseDTO(
                attempt.getId(),
                attempt.getOrder().getOrderNumber(),
                attempt.getOrder().getStatus().name(),
                attempt.getOrder().getPaymentStatus().name(),
                attempt.getCfPaymentId(),
                attempt.getPaymentStatus(),
                attempt.getPaymentAmount(),
                attempt.getPaymentMessage(),
                attempt.getCreatedAt());
    }
}
