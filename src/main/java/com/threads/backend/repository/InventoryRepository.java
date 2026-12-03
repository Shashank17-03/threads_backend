package com.threads.backend.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.threads.backend.entity.InventoryEntity;

import jakarta.persistence.LockModeType;

public interface InventoryRepository extends JpaRepository<InventoryEntity, Long> {

    // Retrieves inventory for a product variant.
    Optional<InventoryEntity> findByVariantId(Long variantId);

    // Stock records for many variants in one query (avoids one query per size).
    List<InventoryEntity> findByVariantIdIn(Collection<Long> variantIds);

    // Checks whether inventory exists for a product variant.
    boolean existsByVariantId(Long variantId);

    // All stock records with their variant and product in one query (admin list).
    @Query("""
            SELECT i FROM InventoryEntity i
            JOIN FETCH i.variant v
            JOIN FETCH v.product
            ORDER BY i.id
            """)
    List<InventoryEntity> findAllWithVariantAndProduct();

    // Variants at or below their reorder level, lowest stock first.
    @Query("""
            SELECT i FROM InventoryEntity i
            JOIN FETCH i.variant v
            JOIN FETCH v.product
            WHERE i.availableQuantity <= i.reorderLevel
            ORDER BY i.availableQuantity, i.id
            """)
    List<InventoryEntity> findLowStockWithVariantAndProduct();

    // Retrieves and locks inventory during checkout.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM InventoryEntity i WHERE i.variant.id = :variantId")
    Optional<InventoryEntity> findByVariantIdForUpdate(@Param("variantId") Long variantId);
}
