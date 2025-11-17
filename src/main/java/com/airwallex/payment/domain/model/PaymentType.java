package com.airwallex.payment.domain.model;

/**
 * Classifies the type / rail preference of a payment instruction.
 *
 * <p>The Payment Orchestrator uses this to select the appropriate Rail Adapter
 * and routing strategy.
 *
 * <p>BIAN alignment: Payment Order Type attribute in the Payment Instruction
 * Service Domain BOM.
 */
public enum PaymentType {

    /**
     * Internal wallet-to-wallet transfer within the Airwallex platform.
     * Fastest (sub-second), no external rail involved.
     */
    INTERNAL_WALLET,

    /**
     * Payout via local domestic payment rails (e.g. NPP/Osko in AU, FPS in UK,
     * RTP in US, SEPA Instant in EU). Prefer over SWIFT for cost and speed.
     */
    LOCAL_RAIL,

    /**
     * Cross-border payout via SWIFT correspondent banking network.
     */
    SWIFT,

    /**
     * Payout via card network (e.g. Visa Direct, Mastercard Send).
     */
    CARD_PAYOUT,

    /**
     * Bulk / batch disbursement — many recipients in a single API call
     * (payroll, marketplace, supplier payments). Individual items may fan out
     * to different rail types.
     */
    BULK_BATCH,

    /**
     * Inbound payment acceptance — settlement of received funds into a wallet.
     */
    INBOUND_SETTLEMENT,

    /**
     * Chargeback reversal or dispute-initiated reversal.
     */
    REVERSAL;

    /** Returns true if the type involves an external rail (network hop outside Airwallex). */
    public boolean isExternal() {
        return switch (this) {
            case LOCAL_RAIL, SWIFT, CARD_PAYOUT -> true;
            default -> false;
        };
    }
}
