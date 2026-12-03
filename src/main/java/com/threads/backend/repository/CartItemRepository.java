package com.threads.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.threads.backend.entity.CartItemEntity;

public interface CartItemRepository extends JpaRepository<CartItemEntity, Long> {

    // Finds an existing cart item using the cart ID and product variant ID.
    Optional<CartItemEntity> findByCartIdAndVariantId(Long cartId, Long variantId);
}
