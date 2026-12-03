
package com.threads.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.threads.backend.dto.CashfreeOrderStatusResponseDTO;
import com.threads.backend.dto.CashfreePaymentResponseDTO;
import com.threads.backend.dto.CashfreeWebhookDTO;
import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.PaymentMethod;
import com.threads.backend.entity.WebhookEventEntity;
import com.threads.backend.exception.ConflictException;
import com.threads.backend.exception.ResourceNotFoundException;
import com.threads.backend.repository.OrderRepository;
import com.threads.backend.repository.WebhookEventRepository;

@Service
public class CashfreeWebhookService {

    private static final Logger logger =
            LoggerFactory.getLogger(CashfreeWebhookService.class);

    private static final int PROCESSING_TIMEOUT_MINUTES = 15;
    private static final String CURRENCY_INR = "INR";
    private static final ZoneId INDIA_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final CashfreeService cashfreeService;
    private final PaymentAttemptTransactionService paymentAttemptService;
    private final PaymentVerificationTransactionService paymentVerificationService;
    private final OrderRepository orderRepository;
    private final WebhookEventRepository webhookEventRepository;
    private final TransactionTemplate transactionTemplate;

    public CashfreeWebhookService(
            CashfreeService cashfreeService,
            PaymentAttemptTransactionService paymentAttemptService,
            PaymentVerificationTransactionService paymentVerificationService,
            OrderRepository orderRepository,
            WebhookEventRepository webhookEventRepository,
            PlatformTransactionManager transactionManager) {

        this.cashfreeService = cashfreeService;
        this.paymentAttemptService = paymentAttemptService;
        this.paymentVerificationService = paymentVerificationService;
        this.orderRepository = orderRepository;
        this.webhookEventRepository = webhookEventRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    // Processes a signed Cashfree webhook using authoritative API data.
    public void processWebhook(CashfreeWebhookDTO webhook, String rawBody) {

        // Refund, settlement and other events carry no payment block. Acknowledge them
        // so Cashfree stops retrying; only payment events change an order.
        if (webhook == null
                || webhook.type() == null
                || !webhook.type().startsWith("PAYMENT_")
                || webhook.data() == null
                || webhook.data().payment() == null) {

            logger.info(
                    "Cashfree webhook ignored: unsupported event type {}",
                    webhook == null ? null : webhook.type());

            return;
        }

        validateWebhook(webhook);

        String orderNumber = webhook.data().order().orderId();
        String cfPaymentId = webhook.data().payment().cfPaymentId();
        String idempotencyKey = generateIdempotencyKey(rawBody);

        LocalDateTime claimTime = claimWebhookEvent(
                idempotencyKey,
                webhook.type(),
                cfPaymentId);

        if (claimTime == null) {
            logger.info(
                    "Cashfree webhook ignored because it is already processed or being processed");
            return;
        }

        try {
            processPayment(orderNumber, webhook);

            updateWebhookEventStatus(
                    idempotencyKey,
                    claimTime,
                    "PROCESSED");

            logger.info(
                    "Cashfree webhook processed for order {}",
                    orderNumber);

        } catch (RuntimeException exception) {

            try {
                updateWebhookEventStatus(
                        idempotencyKey,
                        claimTime,
                        "FAILED");

            } catch (RuntimeException statusException) {
                logger.error(
                        "Unable to update failed webhook event status",
                        statusException);
            }

            logger.error(
                    "Cashfree webhook processing failed for order {}",
                    orderNumber,
                    exception);

            throw exception;
        }
    }

    // Claims a new webhook event without locking a row that does not exist.
    private LocalDateTime claimWebhookEvent(
            String idempotencyKey,
            String eventType,
            String cfPaymentId) {

        try {
            // First attempt: insert the event directly.
            return transactionTemplate.execute(status -> {

                WebhookEventEntity event = new WebhookEventEntity(
                        idempotencyKey,
                        eventType,
                        cfPaymentId);

                event.setProcessingStatus("PROCESSING");

                return webhookEventRepository
                        .saveAndFlush(event)
                        .getProcessingStartedAt();
            });

        } catch (DataIntegrityViolationException exception) {

            // The event may already exist because another request inserted it.
            // The failed insert transaction has rolled back.
            return transactionTemplate.execute(status -> {

                WebhookEventEntity event = webhookEventRepository
                        .findByIdempotencyKeyForUpdate(idempotencyKey)
                        .orElseThrow(() -> exception);

                return claimExistingEvent(event);
            });
        }
    }

    // Reclaims failed or abandoned events while protecting active processing.
    private LocalDateTime claimExistingEvent(WebhookEventEntity event) {

        if ("PROCESSED".equalsIgnoreCase(event.getProcessingStatus())) {
            return null;
        }

        if ("PROCESSING".equalsIgnoreCase(event.getProcessingStatus())
                && event.getProcessingStartedAt() != null
                && event.getProcessingStartedAt().isAfter(
                        LocalDateTime.now().minusMinutes(
                                PROCESSING_TIMEOUT_MINUTES))) {
            return null;
        }

        event.setProcessingStatus("PROCESSING");

        return webhookEventRepository.saveAndFlush(event)
                .getProcessingStartedAt();
    }

    // Updates the event only if this request still owns the processing claim.
    private void updateWebhookEventStatus(
            String idempotencyKey,
            LocalDateTime claimTime,
            String processingStatus) {

        transactionTemplate.executeWithoutResult(status -> {

            WebhookEventEntity event = webhookEventRepository
                    .findByIdempotencyKeyForUpdate(idempotencyKey)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Webhook event not found"));

            LocalDateTime currentClaimTime =
                    event.getProcessingStartedAt();

            if (currentClaimTime == null
                    || !currentClaimTime.truncatedTo(ChronoUnit.MICROS)
                            .equals(claimTime.truncatedTo(ChronoUnit.MICROS))) {

                logger.warn(
                        "Webhook event status update skipped because processing claim changed");

                return;
            }

            event.setProcessingStatus(processingStatus);
            webhookEventRepository.save(event);
        });
    }

    // Verifies the local THREADS order and Cashfree order before processing payments.
    private void processPayment(
            String orderNumber,
            CashfreeWebhookDTO webhook) {

        CashfreeWebhookDTO.Order webhookOrder = webhook.data().order();
        CashfreeWebhookDTO.Payment webhookPayment = webhook.data().payment();

        OrderEntity localOrder = orderRepository
                .findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Order not found"));

        if (localOrder.getPaymentMethod() != PaymentMethod.CASHFREE) {
            throw new ConflictException(
                    "This order does not use Cashfree payment");
        }

        if (localOrder.getTotalAmount() == null) {
            throw new ConflictException(
                    "THREADS order amount is missing");
        }

        CashfreeOrderStatusResponseDTO cashfreeOrder =
                cashfreeService.getOrder(orderNumber);

        if (!orderNumber.equals(cashfreeOrder.orderId())) {
            throw new ConflictException(
                    "Cashfree order ID does not match the webhook");
        }

        if (localOrder.getCashfreeOrderId() == null
                || !localOrder.getCashfreeOrderId().equals(
                        cashfreeOrder.cfOrderId())) {
            throw new ConflictException(
                    "Cashfree order reference does not match THREADS order");
        }

        validateOrderDetails(localOrder, webhookOrder, cashfreeOrder);
        validateWebhookPaymentDetails(localOrder, webhookPayment);

        List<CashfreePaymentResponseDTO> payments =
                cashfreeService.getPaymentsForOrder(orderNumber);

        boolean webhookPaymentFound = false;
        int successfulPayments = 0;
        CashfreePaymentResponseDTO successfulPayment = null;

        for (CashfreePaymentResponseDTO payment : payments) {

            if (payment.cfPaymentId() == null
                    || payment.paymentStatus() == null
                    || payment.paymentStatus().isBlank()
                    || !orderNumber.equals(payment.orderId())) {
                continue;
            }

            validatePaymentRecord(localOrder, payment);

            String paymentId = String.valueOf(payment.cfPaymentId());

            if (webhookPaymentIdMatches(
                    webhookPayment.cfPaymentId(),
                    paymentId)) {
                webhookPaymentFound = true;
            }

            // Record the actual Cashfree payment timestamp.
            LocalDateTime paymentTime =
                    parsePaymentTime(payment.paymentTime());

            paymentAttemptService.recordPaymentAttempt(
                    orderNumber,
                    paymentId,
                    payment.paymentStatus(),
                    payment.paymentAmount(),
                    payment.paymentCurrency(),
                    payment.paymentMessage(),
                    payment.captured(),
                    paymentTime);

            if ("SUCCESS".equalsIgnoreCase(payment.paymentStatus())
                    && Boolean.TRUE.equals(payment.captured())) {

                successfulPayments++;
                successfulPayment = payment;
            }
        }

        if (!webhookPaymentFound) {
            throw new ConflictException(
                    "Webhook payment ID was not found in Cashfree payment records");
        }

        // Successful duplicate payments are recorded for manual reconciliation.
        if (successfulPayments > 1) {
            logger.error(
                    "Multiple successful Cashfree payments require reconciliation for order {}",
                    orderNumber);
            return;
        }

        if (successfulPayments == 1) {
            paymentVerificationService.confirmSuccessfulPayment(
                    orderNumber,
                    successfulPayment);
        }
    }

    // Converts Cashfree's offset-aware payment timestamp into India local time.
    private LocalDateTime parsePaymentTime(String paymentTime) {

        if (paymentTime == null || paymentTime.isBlank()) {
            return null;
        }

        try {
            return OffsetDateTime
                    .parse(paymentTime)
                    .atZoneSameInstant(INDIA_ZONE)
                    .toLocalDateTime();

        } catch (DateTimeParseException exception) {

            logger.warn(
                    "Cashfree returned an invalid payment timestamp: {}",
                    paymentTime);

            return null;
        }
    }

    // Validates order amount and currency against the local THREADS order.
    private void validateOrderDetails(
            OrderEntity localOrder,
            CashfreeWebhookDTO.Order webhookOrder,
            CashfreeOrderStatusResponseDTO cashfreeOrder) {

        if (webhookOrder.orderAmount() == null
                || cashfreeOrder.orderAmount() == null
                || localOrder.getTotalAmount().compareTo(
                        cashfreeOrder.orderAmount()) != 0
                || webhookOrder.orderAmount().compareTo(
                        cashfreeOrder.orderAmount()) != 0) {

            throw new ConflictException(
                    "Cashfree order amount does not match THREADS order");
        }

        if (!CURRENCY_INR.equalsIgnoreCase(
                    cashfreeOrder.orderCurrency())
                || !CURRENCY_INR.equalsIgnoreCase(
                    webhookOrder.orderCurrency())) {

            throw new ConflictException(
                    "Cashfree order currency must be INR");
        }
    }

    // Cross-checks payment details included in the webhook when available.
    private void validateWebhookPaymentDetails(
            OrderEntity localOrder,
            CashfreeWebhookDTO.Payment webhookPayment) {

        if (webhookPayment.paymentAmount() != null
                && localOrder.getTotalAmount().compareTo(
                        webhookPayment.paymentAmount()) != 0) {

            throw new ConflictException(
                    "Webhook payment amount does not match THREADS order");
        }

        if (webhookPayment.paymentCurrency() != null
                && !CURRENCY_INR.equalsIgnoreCase(
                        webhookPayment.paymentCurrency())) {

            throw new ConflictException(
                    "Webhook payment currency must be INR");
        }
    }

    // Validates each payment record returned by the Cashfree API.
    private void validatePaymentRecord(
            OrderEntity localOrder,
            CashfreePaymentResponseDTO payment) {

        if (payment.paymentAmount() == null
                || localOrder.getTotalAmount().compareTo(
                        payment.paymentAmount()) != 0) {

            throw new ConflictException(
                    "Cashfree payment amount does not match THREADS order");
        }

        if (!CURRENCY_INR.equalsIgnoreCase(payment.paymentCurrency())) {
            throw new ConflictException(
                    "Cashfree payment currency must be INR");
        }
    }

    // Compares the webhook payment ID with Cashfree API payment records.
    private boolean webhookPaymentIdMatches(
            String webhookPaymentId,
            String apiPaymentId) {

        return webhookPaymentId != null
                && apiPaymentId != null
                && webhookPaymentId.equals(apiPaymentId);
    }

    // Validates the required fields before processing the event.
    private void validateWebhook(CashfreeWebhookDTO webhook) {

        if (webhook == null
                || webhook.type() == null
                || webhook.type().isBlank()
                || webhook.data() == null
                || webhook.data().order() == null
                || webhook.data().payment() == null) {

            throw new ConflictException(
                    "Cashfree webhook payload is invalid");
        }

        if (webhook.data().order().orderId() == null
                || webhook.data().order().orderId().isBlank()
                || webhook.data().payment().cfPaymentId() == null
                || webhook.data().payment().cfPaymentId().isBlank()) {

            throw new ConflictException(
                    "Cashfree webhook order or payment ID is missing");
        }
    }

    // Creates a fixed-length SHA-256 key for exact webhook payload deduplication.
    private String generateIdempotencyKey(String rawBody) {

        if (rawBody == null || rawBody.isBlank()) {
            throw new ConflictException(
                    "Cashfree webhook payload is empty");
        }

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hash = digest.digest(
                    rawBody.getBytes(StandardCharsets.UTF_8));

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "Unable to generate webhook idempotency key",
                    exception);
        }
    }
}
