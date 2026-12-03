package com.threads.backend.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.threads.backend.entity.ProductVariantEntity;

public interface ProductVariantRepository extends JpaRepository<ProductVariantEntity, Long> {

    boolean existsByProductIdAndSize(Long productId, String size);

    boolean existsBySku(String sku);

    // Fetches variants along with their associated product.
    @Query("""
            SELECT variant
            FROM ProductVariantEntity variant
            JOIN FETCH variant.product
            WHERE variant.product.id = :productId
            """)
    List<ProductVariantEntity> findByProductIdWithProduct(@Param("productId") Long productId);

    // Fetches a single variant along with its associated product.
    @Query("""
            SELECT variant
            FROM ProductVariantEntity variant
            JOIN FETCH variant.product
            WHERE variant.id = :variantId
            """)
    Optional<ProductVariantEntity> findByIdWithProduct(@Param("variantId") Long variantId);
}
