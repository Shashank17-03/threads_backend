package com.threads.backend.dto;

import java.math.BigDecimal;
import java.util.List;

import com.threads.backend.entity.ProductEntity;

public class AdminProductResponseDTO {

    private Long id;
    private String name;
    private BigDecimal price;
    private String category;
    private String description;
    private String imageUrl;
    private List<ProductVariantResponseDTO> variants;

    public AdminProductResponseDTO(
            Long id,
            String name,
            BigDecimal price,
            String category,
            String description,
            String imageUrl,
            List<ProductVariantResponseDTO> variants) {

        this.id = id;
        this.name = name;
        this.price = price;
        this.category = category;
        this.description = description;
        this.imageUrl = imageUrl;
        this.variants = variants;
    }

    public static AdminProductResponseDTO fromEntity(
            ProductEntity product,
            List<ProductVariantResponseDTO> variants) {

        return new AdminProductResponseDTO(
                product.getId(),
                product.getName(),
                product.getPrice(),
                product.getCategory(),
                product.getDescription(),
                product.getImageUrl(),
                variants
        );
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public List<ProductVariantResponseDTO> getVariants() {
        return variants;
    }
}
