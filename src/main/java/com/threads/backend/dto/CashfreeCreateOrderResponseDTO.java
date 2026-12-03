
package com.threads.backend.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record CashfreeCreateOrderResponseDTO(
        @JsonProperty("cf_order_id") String cfOrderId,
        @JsonProperty("order_id") String orderId,
        @JsonProperty("order_status") String orderStatus,
        @JsonProperty("payment_session_id") String paymentSessionId,
        @JsonProperty("order_amount") BigDecimal orderAmount,
        @JsonProperty("order_currency") String orderCurrency) {
}
