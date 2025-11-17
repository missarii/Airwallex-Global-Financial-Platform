package com.airwallex.payment.application.port.inbound;

import com.airwallex.payment.domain.model.PaymentOrder;

import java.util.List;
import java.util.UUID;

/**
 * Inbound port: Payment query use-case interface.
 *
 * <p>BIAN alignment: Payment Order Service Domain — Retrieve / Notify operations.
 */
public interface PaymentQueryUseCase {

    /**
     * Retrieves a payment order by its internal ID.
     *
     * @param paymentId the internal payment UUID
     * @param customerId the authenticated customer (ownership check)
     * @return the payment order
     * @throws com.airwallex.payment.domain.exception.PaymentNotFoundException if not found
     */
    PaymentOrder getById(UUID paymentId, String customerId);

    /**
     * Retrieves a payment by the client's idempotency key.
     *
     * @param idempotencyKey client-supplied key
     * @param customerId the authenticated customer
     * @return the payment order
     */
    PaymentOrder getByIdempotencyKey(String idempotencyKey, String customerId);

    /**
     * Lists payments for a customer with pagination.
     *
     * @param customerId the customer
     * @param page  zero-based page index
     * @param size  page size (max 100)
     * @return list of payment orders (newest first)
     */
    List<PaymentOrder> listByCustomer(String customerId, int page, int size);
}
