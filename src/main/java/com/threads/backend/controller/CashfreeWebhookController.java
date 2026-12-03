
package com.threads.backend.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.threads.backend.dto.CashfreeWebhookDTO;
import com.threads.backend.service.CashfreeWebhookService;
import com.threads.backend.service.CashfreeWebhookSignatureVerifier;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/api/webhooks")
public class CashfreeWebhookController {

    private static final Logger logger =
            LoggerFactory.getLogger(CashfreeWebhookController.class);

    private final CashfreeWebhookSignatureVerifier signatureVerifier;
    private final CashfreeWebhookService webhookService;
    private final ObjectMapper objectMapper;

    public CashfreeWebhookController(
            CashfreeWebhookSignatureVerifier signatureVerifier,
            CashfreeWebhookService webhookService,
            ObjectMapper objectMapper) {

        this.signatureVerifier = signatureVerifier;
        this.webhookService = webhookService;
        this.objectMapper = objectMapper;
    }

    // Receives and verifies Cashfree payment webhook notifications.
    @PostMapping("/cashfree")
    public ResponseEntity<Void> handleCashfreeWebhook(
            @RequestHeader("x-webhook-signature") String signature,
            @RequestHeader("x-webhook-timestamp") String timestamp,
            @RequestBody String rawBody) {

        // Verify the signature against the original, unmodified request body.
        boolean validSignature = signatureVerifier.verify(
                signature,
                timestamp,
                rawBody);

        if (!validSignature) {
            logger.warn("Rejected Cashfree webhook with invalid signature");

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid webhook signature");
        }

        // A valid signature on an old request could be a replay, so check freshness too.
        if (!signatureVerifier.isTimestampFresh(timestamp)) {
            logger.warn("Rejected Cashfree webhook with a stale or invalid timestamp");

            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Webhook timestamp is outside the allowed window");
        }

        // Deserialize only after signature verification succeeds.
        CashfreeWebhookDTO webhook;

        try {
            webhook = objectMapper.readValue(
                    rawBody,
                    CashfreeWebhookDTO.class);

        } catch (JacksonException exception) {
            logger.warn("Received malformed Cashfree webhook payload");

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid webhook payload",
                    exception);
        }

        webhookService.processWebhook(webhook, rawBody);

        return ResponseEntity.ok().build();
    }
}
