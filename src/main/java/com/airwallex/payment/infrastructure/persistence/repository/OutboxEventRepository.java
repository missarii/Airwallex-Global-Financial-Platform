package com.airwallex.payment.infrastructure.persistence.repository;

import com.airwallex.payment.infrastructure.persistence.entity.OutboxEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * JPA repository for the Transactional Outbox events table.
 */
@Repository
public interface OutboxEventRepository extends JpaRepository<OutboxEventEntity, UUID> {

    /**
     * Finds all unprocessed outbox events ordered by creation time.
     * The relay polls this periodically to publish to Kafka.
     *
     * @param limit max events to fetch per relay cycle
     */
    @Query(value = """
            SELECT * FROM outbox_events
            WHERE processed = false
            ORDER BY created_at ASC
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxEventEntity> findUnprocessedEvents(@Param("limit") int limit);

    /**
     * Marks an outbox event as successfully published.
     */
    @Modifying
    @Query("UPDATE OutboxEventEntity o SET o.processed = true, o.processedAt = :at WHERE o.id = :id")
    void markAsProcessed(@Param("id") UUID id, @Param("at") Instant at);

    /**
     * Increments the attempt count and records the last error for a failed delivery.
     */
    @Modifying
    @Query("""
            UPDATE OutboxEventEntity o
            SET o.attemptCount = o.attemptCount + 1, o.lastError = :error
            WHERE o.id = :id
            """)
    void recordFailedAttempt(@Param("id") UUID id, @Param("error") String error);

    /**
     * Finds events that have failed more than the given attempt threshold
     * for alerting / DLQ handling.
     */
    List<OutboxEventEntity> findByProcessedFalseAndAttemptCountGreaterThan(int threshold);
}
