package com.airwallex.payment.application.port.inbound;

import com.airwallex.payment.domain.model.*;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Inbound port: Payment initiation use-case interface.
 *
 * <p>Defines the contract that the REST controller calls to initiate a payment.
 * The implementation handles idempotency checking, schema validation, and
 * dispatches to the Saga orchestrator.
 *
 * <p>BIAN alignment: Payment Instruction Service Domain — Initiate operation.
 */
public interface InitiatePaymentUseCase {

    /**
     * Initiates a new payment order.
     *
     * @param command all data required to initiate a payment
     * @return the created PaymentOrder in INITIATED state
     */
    PaymentOrder initiate(InitiatePaymentCommand command);

    /**
     * Command object carrying all data for a new payment instruction.
     *
     * @param idempotencyKey     client-supplied globally unique key
     * @param clientReference    client's own reference (shown to end-user)
     * @param paymentType        type/rail preference
     * @param sourceWalletId     wallet to debit
     * @param destinationWalletId internal target wallet (null for external)
     * @param destinationAccountToken tokenised external account (null for internal)
     * @param destinationBankCode bank BIC/local code (null for internal)
     * @param destinationCountry ISO 3166-1 alpha-2 destination country
     * @param beneficiaryName    name of the beneficiary
     * @param sourceAmount       amount to debit
     * @param destinationCurrency target currency (same as source for same-currency)
     * @param purposeCode        ISO payment purpose code
     * @param description        human-readable note
     * @param customerId         authenticated customer ID
     * @param requestHash        SHA-256 of the full request body for idempotency
     */
    record InitiatePaymentCommand(
            String       idempotencyKey,
            String       clientReference,
            PaymentType  paymentType,
            String       sourceWalletId,
            String       destinationWalletId,
            String       destinationAccountToken,
            String       destinationBankCode,
            String       destinationCountry,
            String       beneficiaryName,
            Money        sourceAmount,
            String       destinationCurrency,
            String       purposeCode,
            String       description,
            String       customerId,
            String       requestHash
    ) {}
}
