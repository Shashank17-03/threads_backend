package com.threads.backend.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.threads.backend.entity.CustomerFitProfileEntity;

@Repository
public interface CustomerFitProfileRepository extends JpaRepository<CustomerFitProfileEntity, Long> {

    // Retrieves a customer's saved fit profile using their customer ID.
    Optional<CustomerFitProfileEntity> findByCustomerId(Long customerId);
}
