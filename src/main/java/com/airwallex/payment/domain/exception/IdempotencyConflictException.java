package com.airwallex.payment.domain.exception;

/**
 * Thrown when a duplicate idempotency key is detected with a different payload,
 * indicating the client has changed the request body for the same key.
 */
public class IdempotencyConflictException extends RuntimeException {

    private final String idempotencyKey;

    public IdempotencyConflictException(String idempotencyKey) {
        super("Idempotency key conflict — different payload for key: " + idempotencyKey);
        this.idempotencyKey = idempotencyKey;
    }

    public String getIdempotencyKey() { return idempotencyKey; }
}
