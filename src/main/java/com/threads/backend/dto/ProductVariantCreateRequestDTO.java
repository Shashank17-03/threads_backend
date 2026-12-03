
package com.threads.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class ProductVariantCreateRequestDTO {

    @NotBlank(message = "Product size is required")
    @Pattern(
            regexp = "^[A-Za-z0-9 ]{1,10}$",
            message = "Size can contain only letters, numbers and spaces (maximum 10 characters)"
    )
    private String size;

    @NotBlank(message = "SKU is required")
    @Pattern(
            regexp = "^[A-Za-z0-9-]+$",
            message = "SKU can contain only letters, numbers and hyphens"
    )
    private String sku;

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
}
