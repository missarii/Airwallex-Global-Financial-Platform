package com.airwallex.payment.domain.exception;

import java.util.UUID;

/**
 * Thrown when a PaymentOrder is not found by the requested identifier.
 */
public class PaymentNotFoundException extends RuntimeException {

    private final UUID paymentId;
    private final String idempotencyKey;

    public PaymentNotFoundException(UUID paymentId) {
        super("Payment not found: " + paymentId);
        this.paymentId      = paymentId;
        this.idempotencyKey = null;
    }

    public PaymentNotFoundException(String idempotencyKey) {
        super("Payment not found for idempotency key: " + idempotencyKey);
        this.paymentId      = null;
        this.idempotencyKey = idempotencyKey;
    }

    public UUID    getPaymentId()     { return paymentId; }
    public String  getIdempotencyKey(){ return idempotencyKey; }
}
