package com.airwallex.payment.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the Transactional Outbox pattern.
 *
 * <p>Events are written to this table in the SAME database transaction as the
 * business state change. A background relay process reads unprocessed rows and
 * publishes them to Kafka. This guarantees at-least-once delivery without
 * requiring distributed two-phase commit.
 *
 * <p>Schema: outbox_events
 */
@Entity
@Table(
    name = "outbox_events",
    indexes = {
        @Index(name = "idx_outbox_processed",    columnList = "processed"),
        @Index(name = "idx_outbox_event_type",   columnList = "event_type"),
        @Index(name = "idx_outbox_aggregate_id", columnList = "aggregate_id"),
        @Index(name = "idx_outbox_created_at",   columnList = "created_at")
    }
)
@EntityListeners(AuditingEntityListener.class)
public class OutboxEventEntity {

    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    /** Payment order ID this event is associated with. */
    @Column(name = "aggregate_id", nullable = false, columnDefinition = "uuid")
    private UUID aggregateId;

    /** Aggregate type (always "PAYMENT_ORDER" in this service). */
    @Column(name = "aggregate_type", nullable = false, length = 64)
    private String aggregateType;

    /** BIAN / domain event type (e.g. "PAYMENT_INITIATED", "PAYMENT_SETTLED"). */
    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    /** JSON-serialised event payload. */
    @Column(name = "payload", nullable = false, columnDefinition = "text")
    private String payload;

    /** Kafka topic to publish to. */
    @Column(name = "kafka_topic", nullable = false, length = 255)
    private String kafkaTopic;

    /** Whether this event has been published to Kafka. */
    @Column(name = "processed", nullable = false)
    private boolean processed = false;

    /** Timestamp when the event was successfully published. */
    @Column(name = "processed_at")
    private Instant processedAt;

    /** Number of delivery attempts (for retry tracking). */
    @Column(name = "attempt_count", nullable = false)
    private int attemptCount = 0;

    /** Last error message if delivery failed. */
    @Column(name = "last_error", length = 2048)
    private String lastError;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    // ─── Getters & Setters ────────────────────────────────────────────────────

    public UUID    getId()            { return id; }
    public void    setId(UUID id)     { this.id = id; }
    public UUID    getAggregateId()   { return aggregateId; }
    public void    setAggregateId(UUID v){ this.aggregateId = v; }
    public String  getAggregateType() { return aggregateType; }
    public void    setAggregateType(String v){ this.aggregateType = v; }
    public String  getEventType()     { return eventType; }
    public void    setEventType(String v){ this.eventType = v; }
    public String  getPayload()       { return payload; }
    public void    setPayload(String v)  { this.payload = v; }
    public String  getKafkaTopic()    { return kafkaTopic; }
    public void    setKafkaTopic(String v){ this.kafkaTopic = v; }
    public boolean isProcessed()      { return processed; }
    public void    setProcessed(boolean v){ this.processed = v; }
    public Instant getProcessedAt()   { return processedAt; }
    public void    setProcessedAt(Instant v){ this.processedAt = v; }
    public int     getAttemptCount()  { return attemptCount; }
    public void    setAttemptCount(int v){ this.attemptCount = v; }
    public String  getLastError()     { return lastError; }
    public void    setLastError(String v){ this.lastError = v; }
    public Instant getCreatedAt()     { return createdAt; }
}
