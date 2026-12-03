package com.threads.backend.dto;

import com.threads.backend.entity.ProductVariantEntity;

// Customer-facing variant: shows size and availability without exposing exact stock.
public class ProductVariantPublicResponseDTO {

    private Long variantId;
    private String size;
    private boolean inStock;

    public ProductVariantPublicResponseDTO() {
    }

    public ProductVariantPublicResponseDTO(
            ProductVariantEntity variant,
            boolean inStock) {

        this.variantId = variant.getId();
        this.size = variant.getSize();
        this.inStock = inStock;
    }

    public Long getVariantId() {
        return variantId;
    }

    public String getSize() {
        return size;
    }

    public boolean isInStock() {
        return inStock;
    }
}
