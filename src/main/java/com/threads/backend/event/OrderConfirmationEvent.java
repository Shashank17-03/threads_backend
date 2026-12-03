
package com.threads.backend.event;

import com.threads.backend.dto.OrderResponseDTO;

public class OrderConfirmationEvent {

    private final String customerEmail;
    private final String customerName;
    private final OrderResponseDTO order;

    public OrderConfirmationEvent(
            String customerEmail,
            String customerName,
            OrderResponseDTO order) {

        this.customerEmail = customerEmail;
        this.customerName = customerName;
        this.order = order;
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
}
