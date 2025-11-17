package com.airwallex.payment.infrastructure.rail;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * SWIFT rail adapter for cross-border correspondent banking payments.
 *
 * <p>Generates a SWIFT UETR (Unique End-to-end Transaction Reference) compliant
 * with the ISO 20022 / gpi standard. In production this would call the SWIFT
 * gpi API or a correspondent bank API.
 *
 * <p>BIAN alignment: Payment Execution — SWIFT Correspondent Banking step.
 */
@Component
public class SwiftRailAdapter implements PaymentRailPort {

    private static final Logger log = LoggerFactory.getLogger(SwiftRailAdapter.class);

    @Override
    public String railId() { return "SWIFT"; }

    @Override
    @CircuitBreaker(name = "swiftRail", fallbackMethod = "submitFallback")
    public RailSubmissionResult submit(RailSubmissionCommand command) {
        log.info("SWIFT rail: submitting paymentId={} destination={}",
                command.paymentOrderId(), command.destinationCountryCode());

        // SWIFT UETR — UUID v4 format per ISO 20022 gpi
        String uetr = UUID.randomUUID().toString().toLowerCase();

        log.info("SWIFT instruction submitted paymentId={} UETR={}", command.paymentOrderId(), uetr);
        return new RailSubmissionResult(uetr, RailSubmissionStatus.ACCEPTED,
                "SWIFT gpi instruction submitted, UETR=" + uetr);
    }

    @Override
    public RailStatusResult queryStatus(String railReference) {
        // In production: call SWIFT gpi tracker API
        log.info("SWIFT status query UETR={}", railReference);
        return new RailStatusResult(railReference, RailPaymentStatus.IN_PROGRESS,
                "SWIFT payment in transit", Instant.now());
    }

    @Override
    public boolean recall(String railReference, String reason) {
        log.info("SWIFT gCCT recall requested UETR={} reason={}", railReference, reason);
        // In production: send gCCT recall message via SWIFT gpi
        return true; // SWIFT supports recall via gpi
    }

    @Override
    public boolean supports(String sourceCurrency, String destinationCurrency, String destinationCountry) {
        // SWIFT supports almost all currency/country combinations
        return destinationCountry != null && !destinationCountry.isBlank();
    }

    public RailSubmissionResult submitFallback(RailSubmissionCommand command, Exception ex) {
        log.error("SWIFT rail circuit open for paymentId={}", command.paymentOrderId(), ex);
        return new RailSubmissionResult(null, RailSubmissionStatus.ERROR,
                "SWIFT rail temporarily unavailable");
    }
}
