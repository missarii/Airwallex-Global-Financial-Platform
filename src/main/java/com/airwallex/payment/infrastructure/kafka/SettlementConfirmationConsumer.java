package com.airwallex.payment.infrastructure.kafka;

import com.airwallex.payment.application.saga.PaymentSagaOrchestrator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * Consumes rail settlement confirmations and drives the final Saga step,
 * which finalises ledger movements and marks the payment SETTLED.
 */
@Component
public class SettlementConfirmationConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(SettlementConfirmationConsumer.class);

    private final PaymentSagaOrchestrator sagaOrchestrator;
    private final ObjectMapper objectMapper;
    private final MeterRegistry meterRegistry;

    public SettlementConfirmationConsumer(PaymentSagaOrchestrator sagaOrchestrator,
                                          ObjectMapper objectMapper,
                                          MeterRegistry meterRegistry) {
        this.sagaOrchestrator = sagaOrchestrator;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
    }

    @KafkaListener(
            topics = "${airwallex.kafka.settlement-topic:airwallex.rails.settlement-confirmations}",
            groupId = "${spring.kafka.consumer.group-id:airwallex-payment-service}")
    public void onMessage(String payload, Acknowledgment ack) {
        try {
            JsonNode node = objectMapper.readTree(payload);
            UUID paymentId = UUID.fromString(node.path("paymentId").asText());
            log.info("Settlement confirmation received paymentId={}", paymentId);
            sagaOrchestrator.settle(paymentId);
            meterRegistry.counter("settlement.confirmations.consumed").increment();
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed to process settlement confirmation payload={}", payload, ex);
            meterRegistry.counter("settlement.confirmations.failed").increment();
        }
    }

    // -- additional consumer behaviour is appended here --
}
