package com.airwallex.payment.infrastructure.kafka;

import com.airwallex.payment.infrastructure.persistence.entity.OutboxEventEntity;
import com.airwallex.payment.infrastructure.persistence.repository.OutboxEventRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class OutboxRelayServiceTest {

    /**
     * KafkaTemplate stub that records (or rejects) sends. Hand written rather
     * than mocked because the concrete Spring class is awkward to instrument.
     */
    static final class StubKafkaTemplate extends KafkaTemplate<String, String> {

        private final List<String[]> sent = new ArrayList<>();
        private final boolean failing;

        StubKafkaTemplate(boolean failing) {
            super(stubProducerFactory());
            this.failing = failing;
        }

        private static ProducerFactory<String, String> stubProducerFactory() {
            ProducerFactory<String, String> factory = mock(ProducerFactory.class);
            when(factory.getConfigurationProperties()).thenReturn(Map.of());
            return factory;
        }

        @Override
        public CompletableFuture<SendResult<String, String>> send(
                String topic, String key, String data) {
            if (failing) {
                throw new IllegalStateException("broker unavailable");
            }
            sent.add(new String[]{topic, key, data});
            return CompletableFuture.completedFuture(null);
        }
    }

    private OutboxEventRepository outboxRepository;
    private StubKafkaTemplate kafkaTemplate;
    private SimpleMeterRegistry meterRegistry;
    private OutboxRelayService relayService;

    @BeforeEach
    void setUp() {
        outboxRepository = mock(OutboxEventRepository.class);
        kafkaTemplate = new StubKafkaTemplate(false);
        meterRegistry = new SimpleMeterRegistry();
        relayService = new OutboxRelayService(outboxRepository, kafkaTemplate, meterRegistry);
        ReflectionTestUtils.setField(relayService, "batchSize", 50);
        ReflectionTestUtils.setField(relayService, "maxAttempts", 5);
    }

    private static OutboxEventEntity event(String eventType, String topic, int attempts) {
        OutboxEventEntity event = new OutboxEventEntity();
        event.setId(UUID.randomUUID());
        event.setAggregateId(UUID.randomUUID());
        event.setAggregateType("PAYMENT_ORDER");
        event.setEventType(eventType);
        event.setKafkaTopic(topic);
        event.setPayload("{}");
        event.setAttemptCount(attempts);
        return event;
    }

    @Test
    @DisplayName("An empty batch performs no work")
    void emptyBatchIsNoOp() {
        when(outboxRepository.findUnprocessedEvents(50)).thenReturn(List.of());

        relayService.relay();

        verify(outboxRepository).findUnprocessedEvents(50);
        verify(outboxRepository, never()).markAsProcessed(any(), any());
        assertTrue(kafkaTemplate.sent.isEmpty());
        assertEquals(0.0, meterRegistry.counter("outbox.events.published").count());
    }

    @Test
    @DisplayName("Poisoned events are skipped once the attempt threshold is reached")
    void skipsPoisonedEvents() {
        when(outboxRepository.findUnprocessedEvents(50))
                .thenReturn(List.of(event("PAYMENT_SETTLED", "airwallex.payments.settled", 5)));

        relayService.relay();

        assertTrue(kafkaTemplate.sent.isEmpty());
        verify(outboxRepository, never()).markAsProcessed(any(), any());
        verify(outboxRepository, never()).recordFailedAttempt(any(), anyString());
        assertEquals(1.0, meterRegistry
                .counter("outbox.dlq.events", "event_type", "PAYMENT_SETTLED").count());
    }

    @Test
    @DisplayName("Unprocessed events are published and marked processed")
    void publishesAndMarksProcessed() {
        OutboxEventEntity pending =
                event("PAYMENT_INITIATED", "airwallex.payments.lifecycle", 0);
        when(outboxRepository.findUnprocessedEvents(50)).thenReturn(List.of(pending));

        relayService.relay();

        assertEquals(1, kafkaTemplate.sent.size());
        assertArrayEquals(new String[]{"airwallex.payments.lifecycle",
                pending.getAggregateId().toString(), "{}"}, kafkaTemplate.sent.get(0));
        verify(outboxRepository).markAsProcessed(eq(pending.getId()), any());
        assertEquals(1.0, meterRegistry.counter("outbox.events.published",
                "event_type", "PAYMENT_INITIATED",
                "topic", "airwallex.payments.lifecycle").count());
    }

    @Test
    @DisplayName("A failed delivery increments the attempt count instead of dropping the event")
    void recordsFailedDeliveryAttempt() {
        kafkaTemplate = new StubKafkaTemplate(true);
        relayService = new OutboxRelayService(outboxRepository, kafkaTemplate, meterRegistry);
        ReflectionTestUtils.setField(relayService, "batchSize", 50);
        ReflectionTestUtils.setField(relayService, "maxAttempts", 5);
        OutboxEventEntity pending = event("PAYMENT_SETTLED", "airwallex.payments.settled", 0);
        when(outboxRepository.findUnprocessedEvents(50)).thenReturn(List.of(pending));

        relayService.relay();

        verify(outboxRepository).recordFailedAttempt(eq(pending.getId()), anyString());
        verify(outboxRepository, never()).markAsProcessed(any(), any());
        assertEquals(1.0, meterRegistry
                .counter("outbox.events.failed", "event_type", "PAYMENT_SETTLED").count());
    }


}
