package com.threads.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

// One size of a new product, with its SKU and starting stock.
public class ProductVariantStockCreateRequestDTO {

    @NotBlank(message = "Product size is required")
    @Pattern(
            regexp = "^[A-Za-z0-9 ]{1,10}$",
            message = "Size can contain only letters, numbers and spaces (maximum 10 characters)"
    )
    private String size;

    // Optional: when left empty, the SKU is generated as THR-<productId>-<size>.
    @Pattern(
            regexp = "^[A-Za-z0-9-]{0,50}$",
            message = "SKU can contain only letters, numbers and hyphens (maximum 50 characters)"
    )
    private String sku;

    @Min(value = 0, message = "Available quantity cannot be negative")
    @Max(value = 1000000, message = "Available quantity is too large")
    private int availableQuantity;

    @Min(value = 0, message = "Reorder level cannot be negative")
    @Max(value = 1000000, message = "Reorder level is too large")
    private int reorderLevel;

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public int getAvailableQuantity() {
        return availableQuantity;
    }

    public void setAvailableQuantity(int availableQuantity) {
        this.availableQuantity = availableQuantity;
    }

    public int getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(int reorderLevel) {
        this.reorderLevel = reorderLevel;
    }
}
