package com.threads.backend.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.threads.backend.entity.WebhookEventEntity;
import com.threads.backend.repository.PaymentAttemptRepository;
import com.threads.backend.repository.WebhookEventRepository;

// Finds webhook events that were never processed successfully and maps them to an order,
// so a scheduled job can re-verify the payment directly with Cashfree.
@Service
public class WebhookRecoveryService {

    // Events older than this are left for an admin; the payment is still visible in reconciliation.
    static final int RECOVERY_WINDOW_HOURS = 24;

    // A webhook handler normally finishes in seconds; this is a safe "it crashed" threshold.
    static final int STUCK_AFTER_MINUTES = 15;

    // Failed events are retried only after a short pause, so we do not race the live retry from Cashfree.
    static final int RETRY_AFTER_MINUTES = 2;

    private final WebhookEventRepository webhookEventRepository;
    private final PaymentAttemptRepository paymentAttemptRepository;

    public WebhookRecoveryService(
            WebhookEventRepository webhookEventRepository,
            PaymentAttemptRepository paymentAttemptRepository) {
        this.webhookEventRepository = webhookEventRepository;
        this.paymentAttemptRepository = paymentAttemptRepository;
    }

    // One recoverable event and the order it belongs to.
    public record RecoverableEvent(String idempotencyKey, String orderNumber) {
    }

    @Transactional(readOnly = true)
    public List<RecoverableEvent> findRecoverableEvents() {

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime windowStart = now.minusHours(RECOVERY_WINDOW_HOURS);

        List<WebhookEventEntity> events = new ArrayList<>(
                webhookEventRepository
                        .findTop50ByProcessingStatusAndReceivedAtAfterOrderByReceivedAtAsc(
                                "FAILED", windowStart));

        events.addAll(
                webhookEventRepository
                        .findTop50ByProcessingStatusAndProcessingStartedAtBeforeAndReceivedAtAfterOrderByReceivedAtAsc(
                                "PROCESSING",
                                now.minusMinutes(STUCK_AFTER_MINUTES),
                                windowStart));

        List<RecoverableEvent> result = new ArrayList<>();

        for (WebhookEventEntity event : events) {

            if ("FAILED".equals(event.getProcessingStatus())
                    && event.getReceivedAt().isAfter(
                            now.minusMinutes(RETRY_AFTER_MINUTES))) {
                continue;
            }

            if (event.getCfPaymentId() == null) {
                continue;
            }

            // The payment attempt is recorded before confirmation, so it links event -> order.
            paymentAttemptRepository
                    .findByCfPaymentId(event.getCfPaymentId())
                    .ifPresent(attempt -> result.add(new RecoverableEvent(
                            event.getIdempotencyKey(),
                            attempt.getOrder().getOrderNumber())));
        }

        return result;
    }

    // Marks the event as handled once Cashfree has been re-checked successfully.
    @Transactional
    public void markRecovered(String idempotencyKey) {

        webhookEventRepository
                .findByIdempotencyKeyForUpdate(idempotencyKey)
                .ifPresent(event -> {
                    if (!"PROCESSED".equalsIgnoreCase(event.getProcessingStatus())) {
                        event.setProcessingStatus("PROCESSED");
                        webhookEventRepository.save(event);
                    }
                });
    }
}
