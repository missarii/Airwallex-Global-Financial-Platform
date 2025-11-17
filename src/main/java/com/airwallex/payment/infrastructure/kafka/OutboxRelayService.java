package com.airwallex.payment.infrastructure.kafka;

import com.airwallex.payment.infrastructure.persistence.entity.OutboxEventEntity;
import com.airwallex.payment.infrastructure.persistence.repository.OutboxEventRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Transactional Outbox relay service.
 *
 * <p>Polls the {@code outbox_events} table for unprocessed events and publishes
 * them to Kafka. Uses {@code FOR UPDATE SKIP LOCKED} to safely handle multiple
 * relay instances in parallel without double-publishing.
 *
 * <p>On success: marks the row as processed.
 * On failure: increments attempt count; events exceeding the threshold are
 * flagged for alerting / Dead-Letter-Queue.
 */
@Service
public class OutboxRelayService {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelayService.class);

    @Value("${airwallex.outbox.batch-size:50}")
    private int batchSize;

    @Value("${airwallex.outbox.max-attempts:5}")
    private int maxAttempts;

    private final OutboxEventRepository   outboxRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final MeterRegistry           meterRegistry;

    public OutboxRelayService(OutboxEventRepository outboxRepository,
                              KafkaTemplate<String, String> kafkaTemplate,
                              MeterRegistry meterRegistry) {
        this.outboxRepository = outboxRepository;
        this.kafkaTemplate    = kafkaTemplate;
        this.meterRegistry    = meterRegistry;
    }

    /**
     * Runs every 200ms to relay pending outbox events to Kafka.
     * The 200ms polling interval ensures low latency without overwhelming the DB.
     */
    @Scheduled(fixedDelay = 200)
    @Transactional
    public void relay() {
        List<OutboxEventEntity> pending = outboxRepository.findUnprocessedEvents(batchSize);

        if (pending.isEmpty()) return;

        log.debug("Outbox relay processing {} events", pending.size());

        for (OutboxEventEntity event : pending) {
            if (event.getAttemptCount() >= maxAttempts) {
                log.error("Outbox event exceeded max attempts id={} eventType={}",
                        event.getId(), event.getEventType());
                meterRegistry.counter("outbox.dlq.events",
                        "event_type", event.getEventType()).increment();
                continue;  // alert monitoring picks this up
            }

            try {
                // Publish to Kafka — key is the aggregateId for partition assignment
                kafkaTemplate.send(
                        event.getKafkaTopic(),
                        event.getAggregateId().toString(),  // Kafka message key
                        event.getPayload()
                ).get();  // synchronous wait for Kafka ACK before marking processed

                outboxRepository.markAsProcessed(event.getId(), Instant.now());

                meterRegistry.counter("outbox.events.published",
                        "event_type", event.getEventType(),
                        "topic", event.getKafkaTopic()).increment();

                log.debug("Outbox event published id={} type={} topic={}",
                        event.getId(), event.getEventType(), event.getKafkaTopic());

            } catch (Exception ex) {
                log.error("Failed to publish outbox event id={} attempt={}",
                        event.getId(), event.getAttemptCount() + 1, ex);
                outboxRepository.recordFailedAttempt(event.getId(), ex.getMessage());
                meterRegistry.counter("outbox.events.failed",
                        "event_type", event.getEventType()).increment();
            }
        }
    }
}
