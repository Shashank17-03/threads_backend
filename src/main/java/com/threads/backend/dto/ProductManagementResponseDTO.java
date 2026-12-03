package com.threads.backend.dto;

import java.util.List;

// The product that was created, with each size, SKU and starting stock.
public class ProductManagementResponseDTO {

    private ProductResponseDTO product;
    private List<InventoryResponseDTO> variants;

    public ProductManagementResponseDTO(
            ProductResponseDTO product,
            List<InventoryResponseDTO> variants) {

        this.product = product;
        this.variants = variants;
    }

    public ProductResponseDTO getProduct() {
        return product;
    }

    public List<InventoryResponseDTO> getVariants() {
        return variants;
    }
}
