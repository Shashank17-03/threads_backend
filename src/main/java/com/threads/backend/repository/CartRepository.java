
package com.threads.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.threads.backend.entity.CartEntity;

public interface CartRepository extends JpaRepository<CartEntity, Long> {

    // Retrieves a customer's cart.
    Optional<CartEntity> findByCustomerId(Long customerId);

    // Locks a customer's cart during checkout using TiDB-compatible SQL.
    @Query(
        value = """
            SELECT *
            FROM carts
            WHERE customer_id = :customerId
            FOR UPDATE
            """,
        nativeQuery = true
    )
    Optional<CartEntity> findByCustomerIdForUpdate(
            @Param("customerId") Long customerId
    );
}
