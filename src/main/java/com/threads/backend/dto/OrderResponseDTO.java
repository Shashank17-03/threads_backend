
package com.threads.backend.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.threads.backend.entity.OrderEntity;
import com.threads.backend.entity.OrderItemEntity;

public class OrderResponseDTO {

    private Long orderId;
    private String orderNumber;
    private Long customerId;
    private String customerName;
    private String customerEmail;
    private String shippingAddress;
    private String contactPhone;
    private BigDecimal totalAmount;
    private String status;
    private String paymentMethod;
    private String paymentStatus;
    private LocalDateTime createdAt;
    private LocalDateTime deliveryConfirmedAt;
    private List<OrderItemResponse> items;

    public OrderResponseDTO() {
    }

    public OrderResponseDTO(
            Long orderId,
            String orderNumber,
            Long customerId,
            String shippingAddress,
            String contactPhone,
            BigDecimal totalAmount,
            String status,
            String paymentMethod,
            String paymentStatus,
            LocalDateTime createdAt,
            List<OrderItemResponse> items) {

        this.orderId = orderId;
        this.orderNumber = orderNumber;
        this.customerId = customerId;
        this.shippingAddress = shippingAddress;
        this.contactPhone = contactPhone;
        this.totalAmount = totalAmount;
        this.status = status;
        this.paymentMethod = paymentMethod;
        this.paymentStatus = paymentStatus;
        this.createdAt = createdAt;
        this.items = items;
    }

    // Converts an order entity into an order response DTO.
    public static OrderResponseDTO fromEntity(OrderEntity order) {

        List<OrderItemResponse> itemResponses = order.getItems()
                .stream()
                .map(OrderItemResponse::fromEntity)
                .toList();

        OrderResponseDTO response = new OrderResponseDTO(
                order.getId(),
                order.getOrderNumber(),
                order.getCustomer().getId(),
                order.getShippingAddress(),
                order.getContactPhone(),
                order.getTotalAmount(),
                order.getStatus().name(),
                order.getPaymentMethod().name(),
                order.getPaymentStatus().name(),
                order.getCreatedAt(),
                itemResponses
        );

        response.customerName = order.getCustomer().getName();
        response.customerEmail = order.getCustomer().getEmail();
        response.deliveryConfirmedAt = order.getDeliveryConfirmedAt();

        return response;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getOrderNumber() {
        return orderNumber;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public String getShippingAddress() {
        return shippingAddress;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public String getStatus() {
        return status;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Time at which the customer confirmed receiving the order (null until then).
    public LocalDateTime getDeliveryConfirmedAt() {
        return deliveryConfirmedAt;
    }

    // True once the customer has confirmed receipt of the shipped order.
    public boolean isDeliveryConfirmed() {
        return deliveryConfirmedAt != null;
    }

    public List<OrderItemResponse> getItems() {
        return items;
    }

    // Represents an individual item inside an order response.
    public static class OrderItemResponse {

        private Long productId;
        private Long variantId;
        private String productName;
        private String size;
        private String sku;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;

        public OrderItemResponse() {
        }

        public OrderItemResponse(
                Long productId,
                Long variantId,
                String productName,
                String size,
                String sku,
                Integer quantity,
                BigDecimal unitPrice,
                BigDecimal subtotal) {

            this.productId = productId;
            this.variantId = variantId;
            this.productName = productName;
            this.size = size;
            this.sku = sku;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
            this.subtotal = subtotal;
        }

        // Converts an order item entity into an order item response.
        public static OrderItemResponse fromEntity(OrderItemEntity item) {

            BigDecimal subtotal = item.getUnitPrice()
                    .multiply(BigDecimal.valueOf(item.getQuantity()));

            return new OrderItemResponse(
                    item.getVariant().getProduct().getId(),
                    item.getVariant().getId(),
                    item.getProductName(),
                    item.getSize(),
                    item.getSku(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    subtotal
            );
        }

        public Long getProductId() {
            return productId;
        }

        public Long getVariantId() {
            return variantId;
        }

        public String getProductName() {
            return productName;
        }

        public String getSize() {
            return size;
        }

        public String getSku() {
            return sku;
        }

        public Integer getQuantity() {
            return quantity;
        }

        public BigDecimal getUnitPrice() {
            return unitPrice;
        }

        public BigDecimal getSubtotal() {
            return subtotal;
        }
    }
}
