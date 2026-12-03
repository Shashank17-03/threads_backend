
package com.threads.backend.dto;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class ProductVariantsCreateRequestDTO {

    @NotNull(message = "Product ID is required")
    @Positive(message = "Product ID must be positive")
    private Long productId;

    @NotEmpty(message = "At least one variant is required")
    @Size(max = 6, message = "Maximum 6 sizes can be added at once")
    @Valid
    private List<ProductVariantCreateRequestDTO> variants;

    public Long getProductId() {
        return productId;
    }

    public void setProductId(Long productId) {
        this.productId = productId;
    }

    public List<ProductVariantCreateRequestDTO> getVariants() {
        return variants;
    }

    public void setVariants(List<ProductVariantCreateRequestDTO> variants) {
        this.variants = variants;
    }
}
