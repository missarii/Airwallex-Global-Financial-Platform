package com.airwallex.payment.infrastructure.observability;

import com.airwallex.payment.infrastructure.persistence.repository.OutboxEventRepository;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Surfaces poisoned outbox events (unprocessed rows that have already
 * exceeded the retry threshold) so alerting pages before settlement
 * events are permanently lost.
 */
@Component("outboxBacklog")
public class OutboxBacklogHealthIndicator implements HealthIndicator {

    /** Anything above this count is treated as an incident. */
    private static final int DEGRADED_THRESHOLD = 100;

    private final OutboxEventRepository outboxRepository;

    public OutboxBacklogHealthIndicator(OutboxEventRepository outboxRepository) {
        this.outboxRepository = outboxRepository;
    }

    @Override
    public Health health() {
        int poisoned = outboxRepository
                .findByProcessedFalseAndAttemptCountGreaterThan(3).size();
        if (poisoned > DEGRADED_THRESHOLD) {
            return Health.down().withDetail("poisonedEvents", poisoned).build();
        }
        return Health.up().withDetail("poisonedEvents", poisoned).build();
    }
}
