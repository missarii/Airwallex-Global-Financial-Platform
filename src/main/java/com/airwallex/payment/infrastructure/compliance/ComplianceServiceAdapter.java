package com.airwallex.payment.infrastructure.compliance;

import com.airwallex.payment.application.port.outbound.ComplianceServicePort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Compliance / Sanctions screening adapter.
 *
 * <p>In production this would call a dedicated sanctions screening provider
 * (e.g. Refinitiv World-Check, Dow Jones, or internal ML-based screening engine)
 * and an internal AML velocity check service.
 *
 * <p>This implementation demonstrates the interface contract and realistic
 * logic flow with configurable mock screening results.
 *
 * <p>BIAN alignment: Risk Model / Compliance Supporting Service Domain.
 */
@Component
public class ComplianceServiceAdapter implements ComplianceServicePort {

    private static final Logger log = LoggerFactory.getLogger(ComplianceServiceAdapter.class);

    /** Hard-coded sanctioned countries for demonstration (real: OFAC/EU/UN lists). */
    private static final Set<String> SANCTIONED_COUNTRIES = Set.of("IR", "KP", "SY", "CU");

    /** AML velocity threshold in minor units (e.g. 10,000,000 = AUD 100,000.00). */
    private static final long AML_VELOCITY_THRESHOLD_MINOR = 10_000_000L;

    @Override
    @CircuitBreaker(name = "sanctionsScreening", fallbackMethod = "screenFallback")
    public ScreeningResult screenPayment(ScreeningRequest request) {
        log.info("Sanctions screening paymentId={} payeeCountry={}",
                request.paymentId(), request.payeeCountry());

        // Check destination country against sanctioned list
        if (request.payeeCountry() != null &&
            SANCTIONED_COUNTRIES.contains(request.payeeCountry().toUpperCase())) {
            log.warn("Sanctions BLOCKED paymentId={} country={}",
                    request.paymentId(), request.payeeCountry());
            return new ScreeningResult(false, "HIGH", "INTERNAL_SANCTIONS_LIST",
                    "Destination country " + request.payeeCountry() + " is on the sanctions list");
        }

        // Name screening (simplified — production uses fuzzy matching + ML scoring)
        if (isScreenedName(request.payeeName())) {
            log.warn("Sanctions BLOCKED paymentId={} payeeName={}",
                    request.paymentId(), request.payeeName());
            return new ScreeningResult(false, "HIGH", "WORLD_CHECK",
                    "Beneficiary name matched sanctions database");
        }

        log.info("Sanctions CLEARED paymentId={}", request.paymentId());
        return new ScreeningResult(true, "LOW", "INTERNAL_SANCTIONS_LIST", "Cleared");
    }

    @Override
    public AmlResult checkAml(String customerId, long amountMinorUnits, String currency) {
        log.info("AML velocity check customerId={} amount={} {}", customerId, amountMinorUnits, currency);

        // Simplified velocity threshold (production: time-windowed aggregate + ML model)
        if (amountMinorUnits > AML_VELOCITY_THRESHOLD_MINOR) {
            log.warn("AML velocity alert customerId={} amount={}", customerId, amountMinorUnits);
            // In production, LARGE transactions are flagged for review, not blocked automatically
            return new AmlResult(true, "HIGH_VALUE_THRESHOLD",
                    "Transaction flagged for enhanced monitoring (amount > 100K)");
        }

        return new AmlResult(true, null, "Cleared");
    }

    /** Circuit breaker fallback — fail safe (treat as pending, route to manual review). */
    public ScreeningResult screenFallback(ScreeningRequest request, Exception ex) {
        log.error("Sanctions screening service unavailable paymentId={}", request.paymentId(), ex);
        // Fail OPEN for circuit breaker on screening — route to manual review
        // This behaviour is configurable per regulatory requirement
        return new ScreeningResult(false, "UNKNOWN", "FALLBACK",
                "Screening service unavailable — manual review required");
    }

    private boolean isScreenedName(String name) {
        // Simplified check — production uses Levenshtein distance + phonetic matching
        return name != null && name.toUpperCase().contains("SANCTIONED_TEST_ENTITY");
    }
}
