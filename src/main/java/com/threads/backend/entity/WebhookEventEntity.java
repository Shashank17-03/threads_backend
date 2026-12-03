
package com.threads.backend.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

@Entity
@Table(name = "webhook_events")
public class WebhookEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 100)
    private String idempotencyKey;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "cf_payment_id", length = 100)
    private String cfPaymentId;

    @Column(name = "processing_status", nullable = false, length = 20)
    private String processingStatus;

    @Column(name = "received_at", nullable = false, updatable = false)
    private LocalDateTime receivedAt;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "processing_started_at")
    private LocalDateTime processingStartedAt;

    protected WebhookEventEntity() {
    }

    public WebhookEventEntity(
            String idempotencyKey,
            String eventType,
            String cfPaymentId) {
        this.idempotencyKey = idempotencyKey;
        this.eventType = eventType;
        this.cfPaymentId = cfPaymentId;
        this.processingStatus = "RECEIVED";
    }

    @PrePersist
    protected void onCreate() {
        receivedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getEventType() {
        return eventType;
    }

    public String getCfPaymentId() {
        return cfPaymentId;
    }

    public String getProcessingStatus() {
        return processingStatus;
    }

    public void setProcessingStatus(String processingStatus) {
        this.processingStatus = processingStatus;

        if ("PROCESSING".equalsIgnoreCase(processingStatus)) {
            this.processingStartedAt = LocalDateTime.now();
            this.processedAt = null;
        } else {
            this.processingStartedAt = null;
            this.processedAt = "PROCESSED".equalsIgnoreCase(processingStatus)
                    ? LocalDateTime.now()
                    : null;
        }
    }

    public LocalDateTime getReceivedAt() {
        return receivedAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }

    public LocalDateTime getProcessingStartedAt() {
        return processingStartedAt;
    }
}
