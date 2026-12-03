
package com.threads.backend.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.threads.backend.entity.ProductEntity;

public interface ProductRepository
        extends JpaRepository<ProductEntity, Long> {

    // ========================================
    // CUSTOMER STOREFRONT — ACTIVE PRODUCTS
    // ========================================

    // Fetch all active products.
    Page<ProductEntity> findByActiveTrue(Pageable pageable);

    // Fetch active products filtered by category.
    Page<ProductEntity> findByActiveTrueAndCategoryIgnoreCase(
            String category,
            Pageable pageable
    );

    // Search active products by name.
    Page<ProductEntity> findByActiveTrueAndNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );

    // Fetch active products filtered by category and name.
    Page<ProductEntity> findByActiveTrueAndCategoryIgnoreCaseAndNameContainingIgnoreCase(
            String category,
            String name,
            Pageable pageable
    );


    // ========================================
    // ADMIN PANEL — ALL PRODUCTS
    // ========================================

    // Search all products by name, including inactive products.
    Page<ProductEntity> findByNameContainingIgnoreCase(
            String name,
            Pageable pageable
    );


    // ========================================
    // STOREFRONT — PRODUCT CATEGORIES
    // ========================================

    // Fetch distinct categories containing active products.
    @Query("""
            SELECT DISTINCT p.category
            FROM ProductEntity p
            WHERE p.active = true
            ORDER BY p.category
            """)
    List<String> findDistinctActiveCategories();

}
