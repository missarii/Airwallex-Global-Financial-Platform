package com.airwallex.payment.application.port.outbound;

import java.util.UUID;

/**
 * Outbound port: Payment Rail adapter interface.
 *
 * <p>Each rail implementation (Internal, Local, SWIFT, Card) implements
 * this interface. The routing engine selects the appropriate adapter and
 * the Saga orchestrator calls it.
 *
 * <p>BIAN alignment: Payment Execution Service Domain — rail submission step.
 */
public interface PaymentRailPort {

    /**
     * Name/identifier of this rail (e.g. "INTERNAL", "LOCAL_AU_NPP", "SWIFT").
     */
    String railId();

    /**
     * Submits a payment to this rail.
     *
     * @param command the rail submission command with all required details
     * @return the rail's network reference (e.g. SWIFT UETR, NPP end-to-end ID)
     */
    RailSubmissionResult submit(RailSubmissionCommand command);

    /**
     * Queries the rail for the current status of a submitted payment.
     *
     * @param railReference the reference returned by {@link #submit}
     */
    RailStatusResult queryStatus(String railReference);

    /**
     * Attempts to recall / return a payment already sent to the rail.
     * Not all rails support this operation.
     *
     * @param railReference the reference to recall
     * @param reason        reason code for the recall
     * @return true if the recall was accepted by the rail
     */
    boolean recall(String railReference, String reason);

    /**
     * Returns true if this rail supports the given currency pair and destination country.
     */
    boolean supports(String sourceCurrency, String destinationCurrency, String destinationCountry);

    // ─── Command / Result records ──────────────────────────────────────────────

    record RailSubmissionCommand(
            UUID   paymentOrderId,
            String clientReference,
            String sourceCurrency,
            String destinationCurrency,
            long   destinationAmountMinorUnits,
            String destinationAccountToken,
            String destinationBankCode,
            String destinationCountryCode,
            String beneficiaryName,
            String purposeCode,
            String description,
            String customerIpAddress
    ) {}

    record RailSubmissionResult(
            String railReference,
            RailSubmissionStatus status,
            String statusDetail
    ) {}

    record RailStatusResult(
            String railReference,
            RailPaymentStatus status,
            String statusDetail,
            java.time.Instant updatedAt
    ) {}

    enum RailSubmissionStatus {
        ACCEPTED,   // rail accepted the instruction
        PENDING,    // rail queued (async confirmation expected)
        REJECTED,   // rail rejected immediately
        ERROR       // technical error submitting
    }

    enum RailPaymentStatus {
        IN_PROGRESS,
        SETTLED,
        RETURNED,
        REJECTED,
        UNKNOWN
    }
}
