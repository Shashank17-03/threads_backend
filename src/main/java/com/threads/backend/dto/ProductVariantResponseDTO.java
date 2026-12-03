package com.threads.backend.dto;

import com.threads.backend.entity.InventoryEntity;
import com.threads.backend.entity.ProductVariantEntity;

public class ProductVariantResponseDTO {

    private Long id;
    private Long productId;
    private String productName;
    private String size;
    private String sku;
    private boolean active;

    // Stock details; null when no inventory record exists for the variant.
    private Integer availableQuantity;
    private Integer reservedQuantity;
    private Integer reorderLevel;

    public ProductVariantResponseDTO(
            Long id,
            Long productId,
            String productName,
            String size,
            String sku,
            boolean active
    ) {
        this.id = id;
        this.productId = productId;
        this.productName = productName;
        this.size = size;
        this.sku = sku;
        this.active = active;
    }

    // Converts a product variant entity into an API response.
    public static ProductVariantResponseDTO fromEntity(ProductVariantEntity variant) {
        return new ProductVariantResponseDTO(
                variant.getId(),
                variant.getProduct().getId(),
                variant.getProduct().getName(),
                variant.getSize(),
                variant.getSku(),
                variant.isActive()
        );
    }

    // Same as fromEntity, with the variant's stock quantities included.
    public static ProductVariantResponseDTO fromEntity(
            ProductVariantEntity variant,
            InventoryEntity inventory) {

        ProductVariantResponseDTO dto = fromEntity(variant);

        if (inventory != null) {
            dto.availableQuantity = inventory.getAvailableQuantity();
            dto.reservedQuantity = inventory.getReservedQuantity();
            dto.reorderLevel = inventory.getReorderLevel();
        }

        return dto;
    }

    public Long getId() {
        return id;
    }

    public Long getProductId() {
        return productId;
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

    public boolean isActive() {
        return active;
    }

    public Integer getAvailableQuantity() {
        return availableQuantity;
    }

    public Integer getReservedQuantity() {
        return reservedQuantity;
    }

    public Integer getReorderLevel() {
        return reorderLevel;
    }
}
