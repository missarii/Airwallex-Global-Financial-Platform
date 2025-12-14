package com.airwallex.payment.infrastructure.kafka;

import com.airwallex.payment.domain.event.PaymentDomainEvent;
import com.airwallex.payment.infrastructure.persistence.entity.OutboxEventEntity;
import com.airwallex.payment.infrastructure.persistence.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class OutboxDomainEventPublisherTest {

    private OutboxEventRepository outboxRepository;
    private OutboxDomainEventPublisher publisher;

    @BeforeEach
    void setUp() {
        outboxRepository = mock(OutboxEventRepository.class);
        ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
        publisher = new OutboxDomainEventPublisher(outboxRepository, objectMapper);
    }

    private static PaymentDomainEvent.PaymentInitiated initiated(UUID paymentId) {
        return new PaymentDomainEvent.PaymentInitiated(paymentId, "CUST-1", "CLIENT-REF",
                "IDEM-1", "INTERNAL_WALLET", "W-100", "AUD", "AUD", 10_000L, Instant.now());
    }

    @Test
    @DisplayName("Publishing writes a serialised, unprocessed outbox row")
    void publishWritesOutboxRow() {
        UUID paymentId = UUID.randomUUID();
        publisher.publish(initiated(paymentId));

        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        OutboxEventEntity saved = captor.getValue();

        assertNotNull(saved.getId());
        assertEquals(paymentId, saved.getAggregateId());
        assertEquals("PAYMENT_ORDER", saved.getAggregateType());
        assertEquals("PAYMENT_INITIATED", saved.getEventType());
        assertEquals("airwallex.payments.lifecycle", saved.getKafkaTopic());
        assertFalse(saved.isProcessed());
        assertEquals(0, saved.getAttemptCount());
        assertTrue(saved.getPayload().contains("CLIENT-REF"));
    }

    @Test
    @DisplayName("Settlement events are routed to the settled topic")
    void routesSettlementEventsToSettledTopic() {
        publisher.publish(new PaymentDomainEvent.PaymentSettled(
                UUID.randomUUID(), "CUST-1", "CLIENT-REF", "AUD", 10_000L, "AUD", 10_000L,
                "RAIL-REF", Instant.now(), Instant.now()));
        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        assertEquals("airwallex.payments.settled", captor.getValue().getKafkaTopic());
        assertEquals("PAYMENT_SETTLED", captor.getValue().getEventType());
    }

    @Test
    @DisplayName("Failed events are routed to the failure topic")
    void routesFailedEventsToFailureTopic() {
        publisher.publish(new PaymentDomainEvent.PaymentFailed(
                UUID.randomUUID(), "CUST-1", "rail rejected", "EXECUTING", Instant.now()));
        ArgumentCaptor<OutboxEventEntity> captor = ArgumentCaptor.forClass(OutboxEventEntity.class);
        verify(outboxRepository).save(captor.capture());
        assertEquals("airwallex.payments.failed", captor.getValue().getKafkaTopic());
    }

    @Test
    @DisplayName("A repository failure is surfaced as an outbox write failure")
    void wrapsRepositoryFailures() {
        when(outboxRepository.save(any(OutboxEventEntity.class)))
                .thenThrow(new RuntimeException("database unavailable"));
        RuntimeException failure = assertThrows(RuntimeException.class,
                () -> publisher.publish(initiated(UUID.randomUUID())));
        assertEquals("Outbox write failed", failure.getMessage());
    }


}
