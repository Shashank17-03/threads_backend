
package com.threads.backend.dto;

import com.threads.backend.entity.InventoryEntity;
import com.threads.backend.entity.ProductVariantEntity;

public class InventoryResponseDTO {

    private Long inventoryId;
    private Long productId;
    private Long variantId;
    private String productName;
    private String size;
    private String sku;
    private int availableQuantity;
    private int reservedQuantity;
    private int reorderLevel;
    private boolean lowStock;

    public InventoryResponseDTO() {
    }

    public InventoryResponseDTO(InventoryEntity inventory) {

        ProductVariantEntity variant = inventory.getVariant();

        this.inventoryId = inventory.getId();
        this.productId = variant.getProduct().getId();
        this.variantId = variant.getId();
        this.productName = variant.getProduct().getName();
        this.size = variant.getSize();
        this.sku = variant.getSku();

        this.availableQuantity = inventory.getAvailableQuantity();
        this.reservedQuantity = inventory.getReservedQuantity();
        this.reorderLevel = inventory.getReorderLevel();

        this.lowStock = availableQuantity <= reorderLevel;
    }

    public Long getInventoryId() {
        return inventoryId;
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

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public int getReservedQuantity() {
        return reservedQuantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public boolean isLowStock() {
        return lowStock;
    }
}
