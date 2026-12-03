package com.threads.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.threads.backend.entity.CartEntity;

import jakarta.persistence.LockModeType;

public interface CartRepository extends JpaRepository<CartEntity, Long> {

    // Retrieves a customer's cart.
    Optional<CartEntity> findByCustomerId(Long customerId);

    // Retrieves and locks a customer's cart during checkout.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CartEntity c WHERE c.customer.id = :customerId")
    Optional<CartEntity> findByCustomerIdForUpdate(@Param("customerId") Long customerId);
}
