
package com.threads.backend.dto;

import com.threads.backend.entity.OrderStatus;

import jakarta.validation.constraints.NotNull;

public class AdminOrderStatusRequestDTO {

    // New status selected by the administrator.
    @NotNull(message = "Order status is required")
    private OrderStatus status;

    public AdminOrderStatusRequestDTO() {
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}
