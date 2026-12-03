
package com.threads.backend.event;

import java.time.LocalDateTime;

import com.threads.backend.dto.OrderResponseDTO;

public class OrderDeliveredEvent {

    private final String customerEmail;
    private final String customerName;
    private final OrderResponseDTO order;
    private final LocalDateTime deliveredAt;

    public OrderDeliveredEvent(
            String customerEmail,
            String customerName,
            OrderResponseDTO order,
            LocalDateTime deliveredAt) {

        this.customerEmail = customerEmail;
        this.customerName = customerName;
        this.order = order;
        this.deliveredAt = deliveredAt;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getCustomerName() {
        return customerName;
    }

    public OrderResponseDTO getOrder() {
        return order;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }
}
