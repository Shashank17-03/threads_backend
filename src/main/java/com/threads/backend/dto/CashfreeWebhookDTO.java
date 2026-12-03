
package com.threads.backend.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CashfreeWebhookDTO(
        String type,
        @JsonProperty("event_time") OffsetDateTime eventTime,
        Data data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Data(
            Order order,
            Payment payment) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Order(
            @JsonProperty("order_id") String orderId,
            @JsonProperty("order_amount") BigDecimal orderAmount,
            @JsonProperty("order_currency") String orderCurrency) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Payment(
            @JsonProperty("cf_payment_id") String cfPaymentId,
            @JsonProperty("payment_status") String paymentStatus,
            @JsonProperty("payment_amount") BigDecimal paymentAmount,
            @JsonProperty("payment_currency") String paymentCurrency,
            @JsonProperty("payment_message") String paymentMessage,
            @JsonProperty("is_captured") Boolean captured,
            @JsonProperty("payment_time") OffsetDateTime paymentTime) {
    }
}
