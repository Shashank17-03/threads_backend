
package com.threads.backend.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import com.threads.backend.config.CashfreeProperties;

@Component
public class CashfreeWebhookSignatureVerifier {

    private final CashfreeProperties cashfreeProperties;

    public CashfreeWebhookSignatureVerifier(CashfreeProperties cashfreeProperties) {
        this.cashfreeProperties = cashfreeProperties;
    }

    public boolean verify(String signature, String timestamp, String rawBody) {
        if (signature == null || signature.isBlank()
                || timestamp == null || timestamp.isBlank()
                || rawBody == null) {
            return false;
        }

        String secretKey = cashfreeProperties.getSecretKey();

        if (secretKey == null || secretKey.isBlank()) {
            return false;
        }

        try {
            String payload = timestamp + rawBody;

            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec secretKeySpec = new SecretKeySpec(
                    secretKey.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256");

            mac.init(secretKeySpec);

            byte[] calculatedSignature = mac.doFinal(
                    payload.getBytes(StandardCharsets.UTF_8));

            byte[] receivedSignature = Base64.getDecoder().decode(signature);

            return MessageDigest.isEqual(calculatedSignature, receivedSignature);

        } catch (Exception exception) {
            return false;
        }
    }

    // Replay protection: a correctly signed webhook is still rejected when its timestamp
    // is too old (or too far in the future). A tolerance of 0 or less turns the check off.
    public boolean isTimestampFresh(String timestamp) {
        return isTimestampFresh(timestamp, Instant.now());
    }

    // Same check against a given "now", so it can be tested without waiting.
    public boolean isTimestampFresh(String timestamp, Instant now) {

        long toleranceSeconds = cashfreeProperties.getWebhookToleranceSeconds();

        if (toleranceSeconds <= 0) {
            return true;
        }

        if (timestamp == null || timestamp.isBlank()) {
            return false;
        }

        long value;

        try {
            value = Long.parseLong(timestamp.trim());
        } catch (NumberFormatException exception) {
            return false;
        }

        // Cashfree sends epoch milliseconds; accept epoch seconds too (10 digits or fewer).
        Instant sentAt = timestamp.trim().length() <= 10
                ? Instant.ofEpochSecond(value)
                : Instant.ofEpochMilli(value);

        long ageSeconds = Math.abs(Duration.between(sentAt, now).toSeconds());

        return ageSeconds <= toleranceSeconds;
    }
}
