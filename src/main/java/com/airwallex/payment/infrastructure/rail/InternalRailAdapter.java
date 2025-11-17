package com.airwallex.payment.infrastructure.rail;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.UUID;

/**
 * Internal wallet-to-wallet rail adapter.
 *
 * <p>Handles transfers between Airwallex wallets. These are
 * near-instantaneous database operations — no external network hop.
 *
 * <p>BIAN alignment: Internal transfer within Current Account Service Domain.
 */
@Component
public class InternalRailAdapter implements PaymentRailPort {

    private static final Logger log = LoggerFactory.getLogger(InternalRailAdapter.class);

    @Override
    public String railId() { return "INTERNAL"; }

    @Override
    public RailSubmissionResult submit(RailSubmissionCommand command) {
        log.info("Internal rail: processing paymentId={}", command.paymentOrderId());
        // Internal transfers are immediate — generate an internal reference
        String internalRef = "INT-" + command.paymentOrderId().toString().substring(0, 8).toUpperCase();
        return new RailSubmissionResult(internalRef, RailSubmissionStatus.ACCEPTED,
                "Internal transfer processed immediately");
    }

    @Override
    public RailStatusResult queryStatus(String railReference) {
        return new RailStatusResult(railReference, RailPaymentStatus.SETTLED,
                "Internal transfer settled", Instant.now());
    }

    @Override
    public boolean recall(String railReference, String reason) {
        return false; // Internal transfers settled immediately, recall not applicable
    }

    @Override
    public boolean supports(String sourceCurrency, String destinationCurrency, String destinationCountry) {
        return true; // Internal rail supports all currencies for wallet transfers
    }
}
