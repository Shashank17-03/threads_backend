package com.threads.backend.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.threads.backend.entity.CustomerEntity;

public interface CustomerRepository extends JpaRepository<CustomerEntity, Long> {

    // Checks whether a customer is already registered with this email.
    boolean existsByEmail(String email);

    // Finds a customer using their email address.
    Optional<CustomerEntity> findByEmail(String email);

    // Admin customer list, optionally filtered by a name or email fragment.
    Page<CustomerEntity> findByNameContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String name, String email, Pageable pageable);
}
