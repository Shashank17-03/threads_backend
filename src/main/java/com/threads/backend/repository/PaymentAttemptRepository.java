
package com.threads.backend.repository;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.threads.backend.entity.PaymentAttemptEntity;

public interface PaymentAttemptRepository extends JpaRepository<PaymentAttemptEntity, Long> {

    Optional<PaymentAttemptEntity> findByCfPaymentId(String cfPaymentId);

    // Admin view of unresolved payments, one page at a time.
    Page<PaymentAttemptEntity> findByReconciliationRequiredTrue(Pageable pageable);
}
