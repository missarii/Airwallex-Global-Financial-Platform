package com.airwallex.payment.domain.model;

/**
 * Full lifecycle state machine for a Payment Order.
 *
 * <p>Valid state transitions:
 * <pre>
 *   INITIATED → VALIDATING → VALIDATED → AUTHORISING → AUTHORISED
 *             → EXECUTING → SENT → SETTLING → SETTLED
 *             → FAILED (from any state)
 *             → CANCELLED (from INITIATED, VALIDATED, AUTHORISED)
 *             → REVERSED (from SETTLED — dispute / chargeback)
 *             → EXPIRED (from INITIATED — idempotency window expired)
 * </pre>
 *
 * <p>BIAN alignment: Payment Order Service Domain lifecycle.
 */
public enum PaymentStatus {

    /**
     * The client has submitted the payment instruction. Basic schema validation passed.
     * Idempotency key recorded. No funds reserved yet.
     */
    INITIATED,

    /**
     * Business validation in progress (beneficiary, limits, sanctions pre-screen).
     */
    VALIDATING,

    /**
     * All business validations passed. Funds not yet reserved.
     */
    VALIDATED,

    /**
     * Fund reservation / authorisation hold in progress.
     */
    AUTHORISING,

    /**
     * Funds successfully reserved. FX rate locked if applicable.
     */
    AUTHORISED,

    /**
     * Saga orchestrator is executing the multi-step payment flow.
     */
    EXECUTING,

    /**
     * The payment instruction has been sent to the external rail / correspondent bank.
     * Awaiting settlement confirmation.
     */
    SENT,

    /**
     * Settlement confirmation received; final ledger movements being applied.
     */
    SETTLING,

    /**
     * Payment fully settled. Funds received by beneficiary. Ledger finalised.
     * Terminal state.
     */
    SETTLED,

    /**
     * A recoverable or unrecoverable failure occurred. Saga compensation has been applied.
     * Terminal state.
     */
    FAILED,

    /**
     * Payment cancelled at client request before execution reached external rail.
     * Reservation released. Terminal state.
     */
    CANCELLED,

    /**
     * Payment reversed post-settlement due to dispute / chargeback.
     * Terminal state (creates a new reversal PaymentOrder).
     */
    REVERSED,

    /**
     * Idempotency window expired without client re-submission. Terminal state.
     */
    EXPIRED;

    // ─── Transition guard helpers ──────────────────────────────────────────────

    /** Returns true if the status is a terminal state (no further transitions possible). */
    public boolean isTerminal() {
        return switch (this) {
            case SETTLED, FAILED, CANCELLED, REVERSED, EXPIRED -> true;
            default -> false;
        };
    }

    /** Returns true if the payment is still actively being processed. */
    public boolean isActive() {
        return switch (this) {
            case INITIATED, VALIDATING, VALIDATED, AUTHORISING,
                 AUTHORISED, EXECUTING, SENT, SETTLING -> true;
            default -> false;
        };
    }

    /** Returns true if cancellation is allowed from this status. */
    public boolean isCancellable() {
        return switch (this) {
            case INITIATED, VALIDATED, AUTHORISED -> true;
            default -> false;
        };
    }

    /**
     * Validates that a transition from this status to {@code next} is legal.
     *
     * @throws IllegalStateException if the transition is not permitted
     */
    public void assertCanTransitionTo(PaymentStatus next) {
        boolean allowed = switch (this) {
            case INITIATED   -> next == VALIDATING || next == FAILED || next == CANCELLED || next == EXPIRED;
            case VALIDATING  -> next == VALIDATED  || next == FAILED || next == CANCELLED;
            case VALIDATED   -> next == AUTHORISING|| next == FAILED || next == CANCELLED;
            case AUTHORISING -> next == AUTHORISED || next == FAILED;
            case AUTHORISED  -> next == EXECUTING  || next == FAILED || next == CANCELLED;
            case EXECUTING   -> next == SENT       || next == FAILED;
            case SENT        -> next == SETTLING   || next == FAILED;
            case SETTLING    -> next == SETTLED    || next == FAILED;
            case SETTLED     -> next == REVERSED;
            case FAILED, CANCELLED, REVERSED, EXPIRED -> false;
        };
        if (!allowed) {
            throw new IllegalStateException(
                    "Illegal payment status transition: " + this + " → " + next);
        }
    }
}
