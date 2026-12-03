
package com.threads.backend.dto;

import java.math.BigDecimal;

public record CashfreeCheckoutResponseDTO(
        String orderNumber,
        String paymentSessionId,
        BigDecimal orderAmount,
        String orderCurrency) {
}
