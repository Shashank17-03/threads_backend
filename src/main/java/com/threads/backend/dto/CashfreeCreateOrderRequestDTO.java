
package com.threads.backend.dto;

import java.math.BigDecimal;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

public record CashfreeCreateOrderRequestDTO(
        @JsonProperty("order_id") String orderId,
        @JsonProperty("order_amount") BigDecimal orderAmount,
        @JsonProperty("order_currency") String orderCurrency,
        @JsonProperty("customer_details") CustomerDetails customerDetails,
        @JsonProperty("order_meta") OrderMeta orderMeta,
        @JsonProperty("order_expiry_time") String orderExpiryTime) {

    public record CustomerDetails(
            @JsonProperty("customer_id") String customerId,
            @JsonProperty("customer_name") String customerName,
            @JsonProperty("customer_email") String customerEmail,
            @JsonProperty("customer_phone") String customerPhone) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record OrderMeta(
            @JsonProperty("return_url") String returnUrl,
            @JsonProperty("notify_url") String notifyUrl) {
    }
}
