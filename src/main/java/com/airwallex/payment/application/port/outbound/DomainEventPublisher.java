package com.airwallex.payment.application.port.outbound;

import com.airwallex.payment.domain.event.PaymentDomainEvent;

/**
 * Outbound port: Domain event publisher.
 *
 * <p>Implementations must guarantee at-least-once delivery via the
 * Transactional Outbox pattern — events are written to the outbox table in
 * the same DB transaction as the state change, then published to Kafka
 * asynchronously by the outbox relay.
 */
public interface DomainEventPublisher {

    /**
     * Enqueues a domain event for reliable publication.
     * This method MUST be called within an active database transaction.
     *
     * @param event the domain event to publish
     */
    void publish(PaymentDomainEvent event);
}
