package com.threads.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.dto.PaymentReconciliationResponseDTO;
import com.threads.backend.entity.PaymentAttemptEntity;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.PaymentAttemptRepository;

@Service
public class PaymentReconciliationService {

    private static final Logger logger =
            LoggerFactory.getLogger(PaymentReconciliationService.class);

    private static final int MAX_PAGE_SIZE = 100;
    private static final int MESSAGE_LIMIT = 500;

    private final PaymentAttemptRepository paymentAttemptRepository;

    public PaymentReconciliationService(
            PaymentAttemptRepository paymentAttemptRepository) {
        this.paymentAttemptRepository = paymentAttemptRepository;
    }

    // Lists captured payments that are not tied to a confirmed order, oldest first.
    @Transactional(readOnly = true)
    public Page<PaymentReconciliationResponseDTO> getPaymentsNeedingReview(
            int page, int size) {

        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by("createdAt").ascending());

        return paymentAttemptRepository
                .findByReconciliationRequiredTrue(pageable)
                .map(PaymentReconciliationResponseDTO::fromEntity);
    }

    // Closes a review item after an admin has handled it (for example refunded it in the
    // Cashfree dashboard). The decision is kept on the payment record, so nothing is lost silently.
    @Transactional
    public PaymentReconciliationResponseDTO resolvePayment(
            Long attemptId, String adminEmail, String note) {

        PaymentAttemptEntity attempt = paymentAttemptRepository
                .findById(attemptId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment attempt not found"));

        if (!attempt.isReconciliationRequired()) {
            throw new ConflictException(
                    "This payment is not waiting for review");
        }

        String record = "RESOLVED by " + adminEmail + ": " + note;
        attempt.setPaymentMessage(
                record.length() > MESSAGE_LIMIT
                        ? record.substring(0, MESSAGE_LIMIT)
                        : record);
        attempt.setReconciliationRequired(false);

        logger.info(
                "Payment attempt {} resolved by {}",
                attemptId,
                adminEmail);

        return PaymentReconciliationResponseDTO.fromEntity(
                paymentAttemptRepository.save(attempt));
    }
}
