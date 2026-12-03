
package com.threads.backend.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.PaymentAttemptEntity;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.OrderRepository;
import com.threads.backend.repository.PaymentAttemptRepository;

@Service
public class PaymentAttemptTransactionService {

    private final OrderRepository orderRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;

    public PaymentAttemptTransactionService(
            OrderRepository orderRepository,
            PaymentAttemptRepository paymentAttemptRepository) {
        this.orderRepository = orderRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
    }

    // Records a payment attempt independently of order confirmation.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordPaymentAttempt(
            String orderNumber,
            String cfPaymentId,
            String paymentStatus,
            java.math.BigDecimal paymentAmount,
            String paymentCurrency,
            String paymentMessage,
            Boolean captured,
            LocalDateTime paymentTime) {

        if (cfPaymentId == null || cfPaymentId.isBlank()
                || paymentStatus == null || paymentStatus.isBlank()) {
            throw new ConflictException(
                    "Cashfree payment attempt details are invalid");
        }

        OrderEntity order = orderRepository
                .findByOrderNumberForUpdate(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        if (order.getPaymentMethod() != PaymentMethod.CASHFREE) {
            throw new ConflictException(
                    "This order does not use Cashfree payment");
        }

        PaymentAttemptEntity attempt = paymentAttemptRepository
                .findByCfPaymentId(cfPaymentId)
                .orElse(null);

        boolean previouslyAccepted = false;

        if (attempt != null) {
            if (!attempt.getOrder().getId().equals(order.getId())) {
                throw new ConflictException(
                        "Cashfree payment ID is already linked to another order");
            }

            // Never downgrade an already successful payment.
            if ("SUCCESS".equalsIgnoreCase(attempt.getPaymentStatus())
                    && !"SUCCESS".equalsIgnoreCase(paymentStatus)) {
                return;
            }

            // Preserve an already confirmed payment attempt.
            previouslyAccepted =
                    "SUCCESS".equalsIgnoreCase(attempt.getPaymentStatus())
                    && Boolean.TRUE.equals(attempt.getCaptured())
                    && !attempt.isReconciliationRequired();

        } else {
            attempt = new PaymentAttemptEntity(
                    order, cfPaymentId, paymentStatus);
        }

        attempt.setPaymentStatus(paymentStatus);
        attempt.setPaymentAmount(paymentAmount);
        attempt.setPaymentCurrency(paymentCurrency);
        attempt.setPaymentMessage(paymentMessage);
        attempt.setCaptured(captured);

        if (paymentTime != null) {
            attempt.setPaymentTime(paymentTime);
        }

        // Successful payments require reconciliation until accepted.
        if ("SUCCESS".equalsIgnoreCase(paymentStatus)
                && Boolean.TRUE.equals(captured)
                && !previouslyAccepted) {
            attempt.setReconciliationRequired(true);
        }

        paymentAttemptRepository.save(attempt);
    }
}
