package com.airwallex.payment.infrastructure.rail;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;

/**
 * Local rail adapter — covers NPP (AU), FPS (UK), SEPA Instant (EU), RTP (US), FAST (SG).
 *
 * <p>In production each domestic rail would be its own adapter with a dedicated
 * API client. This consolidated adapter demonstrates the pattern with injectable
 * channel selection based on destination country.
 *
 * <p>Uses Resilience4j circuit breaker to handle rail outages gracefully.
 *
 * <p>BIAN alignment: Payment Execution — Local Payment Rail step.
 */
@Component
public class LocalRailAdapter implements PaymentRailPort {

    private static final Logger log = LoggerFactory.getLogger(LocalRailAdapter.class);

    /** Countries where Airwallex has local rail connectivity. */
    private static final Set<String> SUPPORTED_COUNTRIES =
            Set.of("AU", "GB", "DE", "FR", "NL", "BE", "IT", "ES", "US", "SG", "HK", "JP", "IN");

    /** Supported same-currency local rail corridors. */
    private static final Set<String> SUPPORTED_PAIRS =
            Set.of("AUD-AUD", "GBP-GBP", "EUR-EUR", "USD-USD", "SGD-SGD", "HKD-HKD", "JPY-JPY", "INR-INR");

    @Override
    public String railId() { return "LOCAL_RAIL"; }

    @Override
    @CircuitBreaker(name = "localRail", fallbackMethod = "submitFallback")
    @Retry(name = "localRail")
    public RailSubmissionResult submit(RailSubmissionCommand command) {
        log.info("Local rail: submitting paymentId={} country={}",
                command.paymentOrderId(), command.destinationCountryCode());

        // In production: call actual local rail API (NPP, FPS, etc.)
        // Here we simulate a successful submission
        String networkRef = selectLocalRailRef(command.destinationCountryCode(),
                command.paymentOrderId().toString());

        log.info("Local rail accepted paymentId={} ref={}", command.paymentOrderId(), networkRef);
        return new RailSubmissionResult(networkRef, RailSubmissionStatus.ACCEPTED,
                "Submitted to local rail for " + command.destinationCountryCode());
    }

    @Override
    public RailStatusResult queryStatus(String railReference) {
        // In production: query local rail API
        return new RailStatusResult(railReference, RailPaymentStatus.IN_PROGRESS,
                "Awaiting local rail confirmation", Instant.now());
    }

    @Override
    public boolean recall(String railReference, String reason) {
        log.info("Local rail recall requested ref={} reason={}", railReference, reason);
        // Most local instant rails do NOT support recall; return false
        return false;
    }

    @Override
    public boolean supports(String sourceCurrency, String destinationCurrency, String destinationCountry) {
        if (destinationCountry == null) return false;
        String pair = sourceCurrency + "-" + destinationCurrency;
        return SUPPORTED_COUNTRIES.contains(destinationCountry) && SUPPORTED_PAIRS.contains(pair);
    }

    /** Circuit breaker fallback — return PENDING for async retry. */
    public RailSubmissionResult submitFallback(RailSubmissionCommand command, Exception ex) {
        log.error("Local rail circuit open for paymentId={}", command.paymentOrderId(), ex);
        return new RailSubmissionResult(null, RailSubmissionStatus.ERROR,
                "Local rail temporarily unavailable: circuit open");
    }

    private String selectLocalRailRef(String country, String paymentId) {
        String prefix = switch (country) {
            case "AU" -> "NPP";
            case "GB" -> "FPS";
            case "US" -> "RTP";
            case "SG" -> "FAST";
            case "HK" -> "FPS-HK";
            default   -> "LOCAL";
        };
        return prefix + "-" + paymentId.substring(0, 8).toUpperCase();
    }
}
