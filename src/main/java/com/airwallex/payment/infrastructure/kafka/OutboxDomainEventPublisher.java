package com.airwallex.payment.infrastructure.kafka;

import com.airwallex.payment.application.port.outbound.DomainEventPublisher;
import com.airwallex.payment.domain.event.PaymentDomainEvent;
import com.airwallex.payment.infrastructure.persistence.entity.OutboxEventEntity;
import com.airwallex.payment.infrastructure.persistence.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Transactional Outbox implementation of {@link DomainEventPublisher}.
 *
 * <p>Writes events to the {@code outbox_events} table in the same database
 * transaction as the business state change. A separate relay
 * ({@link OutboxRelayService}) polls unprocessed rows and publishes to Kafka.
 *
 * <p>This guarantees at-least-once delivery without distributed transactions.
 */
@Component
public class OutboxDomainEventPublisher implements DomainEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(OutboxDomainEventPublisher.class);

    /** Topic routing by event type. */
    private static final Map<String, String> TOPIC_ROUTING = Map.of(
            "PAYMENT_INITIATED",   "airwallex.payments.lifecycle",
            "PAYMENT_VALIDATED",   "airwallex.payments.lifecycle",
            "PAYMENT_AUTHORISED",  "airwallex.payments.lifecycle",
            "PAYMENT_EXECUTING",   "airwallex.payments.lifecycle",
            "PAYMENT_SENT",        "airwallex.payments.lifecycle",
            "PAYMENT_SETTLED",     "airwallex.payments.settled",
            "PAYMENT_FAILED",      "airwallex.payments.failed",
            "PAYMENT_CANCELLED",   "airwallex.payments.lifecycle",
            "PAYMENT_REVERSED",    "airwallex.payments.lifecycle",
            "FX_RATE_LOCKED",      "airwallex.fx.rates"
    );

    private final OutboxEventRepository outboxRepository;
    private final ObjectMapper          objectMapper;

    public OutboxDomainEventPublisher(OutboxEventRepository outboxRepository,
                                      ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.objectMapper     = objectMapper;
    }

    @Override
    public void publish(PaymentDomainEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            String topic   = TOPIC_ROUTING.getOrDefault(event.eventType(),
                                                         "airwallex.payments.lifecycle");

            OutboxEventEntity outboxEvent = new OutboxEventEntity();
            outboxEvent.setId(UUID.randomUUID());
            outboxEvent.setAggregateId(event.paymentId());
            outboxEvent.setAggregateType("PAYMENT_ORDER");
            outboxEvent.setEventType(event.eventType());
            outboxEvent.setPayload(payload);
            outboxEvent.setKafkaTopic(topic);
            outboxEvent.setProcessed(false);
            outboxEvent.setAttemptCount(0);

            outboxRepository.save(outboxEvent);

            log.debug("Outbox event enqueued eventType={} paymentId={} topic={}",
                    event.eventType(), event.paymentId(), topic);

        } catch (Exception e) {
            log.error("Failed to write event to outbox eventType={} paymentId={}",
                    event.eventType(), event.paymentId(), e);
            throw new RuntimeException("Outbox write failed", e);
        }
    }
}
