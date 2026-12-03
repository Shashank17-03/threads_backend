package com.threads.backend.job;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.threads.backend.service.OrderService;
import com.threads.backend.service.WebhookRecoveryService;
import com.threads.backend.service.WebhookRecoveryService.RecoverableEvent;

// Safety net for webhooks that failed or were interrupted.
// Cashfree retries on its own, but we never depend on that: this job re-verifies the order
// with Cashfree's API (the source of truth), so a paid order is never left unconfirmed.
@Component
public class WebhookRecoveryJob {

    private static final Logger logger =
            LoggerFactory.getLogger(WebhookRecoveryJob.class);

    private final WebhookRecoveryService recoveryService;
    private final OrderService orderService;

    public WebhookRecoveryJob(
            WebhookRecoveryService recoveryService,
            OrderService orderService) {
        this.recoveryService = recoveryService;
        this.orderService = orderService;
    }

    @Scheduled(
            fixedDelayString = "${threads.webhooks.recovery-check-ms:300000}",
            initialDelayString = "${threads.webhooks.recovery-initial-delay-ms:60000}")
    public void recoverAbandonedWebhooks() {

        List<RecoverableEvent> events = recoveryService.findRecoverableEvents();

        for (RecoverableEvent event : events) {
            try {
                // Records every payment attempt and confirms the order if it is genuinely paid.
                orderService.reconcileCashfreeOrder(event.orderNumber());
                recoveryService.markRecovered(event.idempotencyKey());

                logger.info("Recovered webhook event for order {}", event.orderNumber());

            } catch (RuntimeException exception) {
                logger.warn(
                        "Webhook recovery failed for order {}: {}",
                        event.orderNumber(),
                        exception.getMessage());
            }
        }
    }
}
