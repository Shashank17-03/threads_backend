
package com.threads.backend.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CashfreePaymentResponseDTO(
        @JsonProperty("cf_payment_id") Long cfPaymentId,
        @JsonProperty("order_id") String orderId,
        @JsonProperty("payment_status") String paymentStatus,
        @JsonProperty("payment_amount") BigDecimal paymentAmount,
        @JsonProperty("payment_currency") String paymentCurrency,
        @JsonProperty("payment_message") String paymentMessage,
        @JsonProperty("is_captured") Boolean captured,
        @JsonProperty("payment_time") String paymentTime) {
}
