package com.airwallex.payment.infrastructure.kafka;

import com.airwallex.payment.application.saga.PaymentSagaOrchestrator;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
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
    private final KafkaTemplate<String, String> kafkaTemplate;

    public SettlementConfirmationConsumer(PaymentSagaOrchestrator sagaOrchestrator,
                                          ObjectMapper objectMapper,
                                          MeterRegistry meterRegistry,
                                          KafkaTemplate<String, String> kafkaTemplate) {
        this.sagaOrchestrator = sagaOrchestrator;
        this.objectMapper = objectMapper;
        this.meterRegistry = meterRegistry;
        this.kafkaTemplate = kafkaTemplate;
    }

    @KafkaListener(
            topics = "${airwallex.kafka.settlement-topic:airwallex.rails.settlement-confirmations}",
            groupId = "${spring.kafka.consumer.group-id:airwallex-payment-service}")
    public void onMessage(String payload, Acknowledgment ack) {
        try {
            UUID paymentId = parsePaymentId(payload);
            log.info("Settlement confirmation received paymentId={}", paymentId);
            sagaOrchestrator.settle(paymentId);
            meterRegistry.counter("settlement.confirmations.consumed").increment();
            ack.acknowledge();
        } catch (Exception ex) {
            log.error("Failed to process settlement confirmation payload={}", payload, ex);
            meterRegistry.counter("settlement.confirmations.failed").increment();
            forwardToDeadLetter(payload, ex);
        }
    }

    /** Routes an unprocessable confirmation to the DLQ for manual replay. */
    private void forwardToDeadLetter(String payload, Exception cause) {
        try {
            kafkaTemplate.send(DLQ_TOPIC, "settlement-confirmation", payload);
        } catch (Exception sendFailure) {
            log.error("Unable to forward settlement confirmation to the DLQ", sendFailure);
        }
    }

    /** Extracts and validates the payment id from a confirmation payload. */
    private UUID parsePaymentId(String payload) throws Exception {
        JsonNode node = objectMapper.readTree(payload);
        String paymentId = node.path("paymentId").asText(null);
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("Settlement confirmation is missing paymentId");
        }
        return UUID.fromString(paymentId);
    }

    private static final String DLQ_TOPIC =
            "airwallex.rails.settlement-confirmations.dlq";

    // -- additional consumer behaviour is appended here --


}
