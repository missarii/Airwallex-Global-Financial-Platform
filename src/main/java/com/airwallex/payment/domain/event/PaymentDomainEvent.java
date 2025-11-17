package com.airwallex.payment.domain.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Base sealed interface for all Payment domain events.
 *
 * <p>All events are immutable records and carry enough context to be
 * processed by downstream consumers without loading additional state.
 * Events are published via the Transactional Outbox pattern.
 *
 * <p>BIAN alignment: Payment Order Service Domain event notifications.
 */
public sealed interface PaymentDomainEvent
        permits PaymentDomainEvent.PaymentInitiated,
                PaymentDomainEvent.PaymentValidated,
                PaymentDomainEvent.PaymentAuthorised,
                PaymentDomainEvent.PaymentExecuting,
                PaymentDomainEvent.PaymentSent,
                PaymentDomainEvent.PaymentSettled,
                PaymentDomainEvent.PaymentFailed,
                PaymentDomainEvent.PaymentCancelled,
                PaymentDomainEvent.PaymentReversed,
                PaymentDomainEvent.FxRateLocked {

    UUID    paymentId();
    String  customerId();
    Instant occurredAt();
    String  eventType();

    // ─── Concrete event records ────────────────────────────────────────────────

    record PaymentInitiated(
            UUID paymentId,
            String customerId,
            String clientReference,
            String idempotencyKey,
            String paymentType,
            String sourceWalletId,
            String sourceCurrency,
            String destinationCurrency,
            long   sourceAmountMinorUnits,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_INITIATED"; }
    }

    record PaymentValidated(
            UUID paymentId,
            String customerId,
            boolean sanctionsCleared,
            boolean amlCleared,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_VALIDATED"; }
    }

    record PaymentAuthorised(
            UUID paymentId,
            String customerId,
            String reservationId,
            boolean fxRequired,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_AUTHORISED"; }
    }

    record PaymentExecuting(
            UUID paymentId,
            String customerId,
            String selectedRail,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_EXECUTING"; }
    }

    record PaymentSent(
            UUID paymentId,
            String customerId,
            String railReference,
            String selectedRail,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_SENT"; }
    }

    record PaymentSettled(
            UUID paymentId,
            String customerId,
            String clientReference,
            String sourceCurrency,
            long   sourceAmountMinorUnits,
            String destinationCurrency,
            long   destinationAmountMinorUnits,
            String railReference,
            Instant settledAt,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_SETTLED"; }
    }

    record PaymentFailed(
            UUID paymentId,
            String customerId,
            String failureReason,
            String previousStatus,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_FAILED"; }
    }

    record PaymentCancelled(
            UUID paymentId,
            String customerId,
            String reason,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_CANCELLED"; }
    }

    record PaymentReversed(
            UUID paymentId,
            UUID reversalPaymentId,
            String customerId,
            String reason,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "PAYMENT_REVERSED"; }
    }

    record FxRateLocked(
            UUID paymentId,
            String customerId,
            UUID fxQuoteId,
            String sourceCurrency,
            String targetCurrency,
            String clientRate,
            Instant lockedAt,
            Instant expiresAt,
            Instant occurredAt
    ) implements PaymentDomainEvent {
        @Override public String eventType() { return "FX_RATE_LOCKED"; }
    }
}
