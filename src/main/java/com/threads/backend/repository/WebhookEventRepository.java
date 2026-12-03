
package com.threads.backend.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.threads.backend.entity.WebhookEventEntity;

import jakarta.persistence.LockModeType;

public interface WebhookEventRepository
        extends JpaRepository<WebhookEventEntity, Long> {

    // Locks an existing webhook event while it is being processed.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT w FROM WebhookEventEntity w
            WHERE w.idempotencyKey = :idempotencyKey
            """)
    Optional<WebhookEventEntity> findByIdempotencyKeyForUpdate(
            @Param("idempotencyKey") String idempotencyKey);

    // Events whose processing failed recently and were never retried successfully.
    List<WebhookEventEntity> findTop50ByProcessingStatusAndReceivedAtAfterOrderByReceivedAtAsc(
            String processingStatus,
            LocalDateTime receivedAfter);

    // Events stuck in PROCESSING (the server probably crashed mid-way).
    List<WebhookEventEntity> findTop50ByProcessingStatusAndProcessingStartedAtBeforeAndReceivedAtAfterOrderByReceivedAtAsc(
            String processingStatus,
            LocalDateTime startedBefore,
            LocalDateTime receivedAfter);
}
