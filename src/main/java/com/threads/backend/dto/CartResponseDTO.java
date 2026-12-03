
package com.threads.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import com.threads.backend.entity.CartEntity;
import com.threads.backend.entity.CartItemEntity;
import com.threads.backend.entity.ProductVariantEntity;

public class CartResponseDTO {

    private Long cartId;
    private Long customerId;
    private List<CartItem> items;
    private BigDecimal totalAmount;

    public CartResponseDTO() {
    }

    // Converts a cart entity into a cart response DTO.
    public CartResponseDTO(CartEntity cart) {
        this.cartId = cart.getId();
        this.customerId = cart.getCustomer().getId();
        this.items = cart.getItems().stream()
                .map(CartItem::new)
                .toList();
        this.totalAmount = items.stream()
                .map(CartItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getCartId() {
        return cartId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public List<CartItem> getItems() {
        return items;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    // Represents an individual item inside the cart response.
    public static class CartItem {

        private Long productId;
        private Long variantId;
        private String productName;
        private String size;
        private String sku;
        private Integer quantity;
        private BigDecimal unitPrice;
        private BigDecimal subtotal;
        private String imageUrl;
        private Integer availableQuantity;

        public CartItem() {
        }

        // Converts a cart item entity into a cart item response.
        public CartItem(CartItemEntity item) {
            ProductVariantEntity variant = item.getVariant();

            this.productId = variant.getProduct().getId();
            this.variantId = variant.getId();
            this.productName = variant.getProduct().getName();
            this.imageUrl = variant.getProduct().getImageUrl();
            this.size = variant.getSize();
            this.sku = variant.getSku();
            this.quantity = item.getQuantity();
            this.availableQuantity = variant.getInventory() == null ? 0 : variant.getInventory().getAvailableQuantity();
            this.unitPrice = variant.getProduct().getPrice();
            this.subtotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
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

        public String getImageUrl() { return imageUrl; }
        public Integer getAvailableQuantity() { return availableQuantity; }
    }
}
