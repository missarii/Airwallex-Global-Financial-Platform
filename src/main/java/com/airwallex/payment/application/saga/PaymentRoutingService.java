package com.airwallex.payment.application.saga;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.domain.model.PaymentType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * Payment routing engine.
 *
 * <p>Implements Airwallex's rail preference logic:
 * <ol>
 *   <li>Internal wallet (fastest, no cost)</li>
 *   <li>Local rail (domestic, low cost, fast)</li>
 *   <li>SWIFT (cross-border fallback)</li>
 * </ol>
 *
 * <p>Rail selection considers the payment type, currency pair, and
 * destination country. Rail adapters self-report their capabilities
 * via the {@link PaymentRailPort#supports} method.
 *
 * <p>BIAN alignment: Payment Order routing decision within Payment Execution.
 */
@Service
public class PaymentRoutingService {

    private static final Logger log = LoggerFactory.getLogger(PaymentRoutingService.class);

    /**
     * Priority order for rail selection (lower index = higher preference).
     */
    private static final List<String> RAIL_PRIORITY = List.of(
            "INTERNAL", "LOCAL_AU_NPP", "LOCAL_UK_FPS", "LOCAL_EU_SEPA_INSTANT",
            "LOCAL_US_RTP", "LOCAL_SG_FAST", "SWIFT"
    );

    /**
     * Selects the most appropriate rail for the given payment order.
     *
     * @param order      the payment order being executed
     * @param railAdapters all registered rail adapters
     * @return the selected rail adapter
     * @throws IllegalStateException if no rail supports the payment
     */
    public PaymentRailPort selectRail(PaymentOrder order, List<PaymentRailPort> railAdapters) {
        String sourceCurrency = order.getSourceAmount().currencyCode();
        String destCurrency   = order.getDestinationAmount().currencyCode();
        String destCountry    = order.getDestination().countryCode();

        // For internal wallet payments, always use INTERNAL rail
        if (order.getPaymentType() == PaymentType.INTERNAL_WALLET) {
            return railAdapters.stream()
                    .filter(r -> "INTERNAL".equals(r.railId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException("INTERNAL rail not registered"));
        }

        // For explicit SWIFT requests, prefer SWIFT
        if (order.getPaymentType() == PaymentType.SWIFT) {
            return railAdapters.stream()
                    .filter(r -> "SWIFT".equals(r.railId()))
                    .filter(r -> r.supports(sourceCurrency, destCurrency, destCountry))
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "SWIFT rail not available for: " + destCountry));
        }

        // For LOCAL_RAIL type — find the best local rail by priority
        // then fall back to SWIFT if no local rail covers the route
        return railAdapters.stream()
                .filter(r -> r.supports(sourceCurrency, destCurrency, destCountry))
                .filter(r -> !"INTERNAL".equals(r.railId()))  // skip internal for external payments
                .sorted(Comparator.comparingInt(r -> railPriorityIndex(r.railId())))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No rail available for " + sourceCurrency + "→" + destCurrency
                        + " to " + destCountry));
    }

    private int railPriorityIndex(String railId) {
        int idx = RAIL_PRIORITY.indexOf(railId);
        return idx == -1 ? Integer.MAX_VALUE : idx;
    }
}
