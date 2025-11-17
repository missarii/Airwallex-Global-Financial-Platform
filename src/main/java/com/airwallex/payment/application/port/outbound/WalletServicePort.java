package com.airwallex.payment.application.port.outbound;

import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.WalletReservation;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Outbound port: Wallet / Ledger service adapter interface.
 *
 * <p>Provides strongly-consistent balance queries, fund reservation,
 * and double-entry ledger movement capabilities.
 *
 * <p>BIAN alignment: Current Account / Wallet Service Domain.
 */
public interface WalletServicePort {

    /**
     * Returns the current available balance of the wallet (total minus reservations).
     *
     * @param walletId the wallet identifier
     * @param currency ISO 4217 currency code
     * @return available balance
     */
    Money getAvailableBalance(String walletId, String currency);

    /**
     * Atomically reserves (holds) funds in the wallet for a payment.
     * Fails with {@link com.airwallex.payment.domain.exception.InsufficientFundsException}
     * if available balance is insufficient.
     *
     * @param reservation the reservation details to create
     * @return the created and persisted reservation
     */
    WalletReservation reserveFunds(WalletReservation reservation);

    /**
     * Releases a previously created reservation back to available balance.
     * Called by Saga compensation on failure or cancellation.
     *
     * @param reservationId the ID of the reservation to release
     */
    void releaseReservation(java.util.UUID reservationId);

    /**
     * Finalises a reservation into a settled debit — moves funds out of the wallet.
     * Called on successful settlement.
     *
     * @param reservationId the reservation to settle
     * @param destinationWalletId target wallet (null for external payouts)
     */
    void settleReservation(java.util.UUID reservationId, String destinationWalletId);

    /**
     * Credits a wallet directly (e.g. for inbound settlement, FX credit leg).
     *
     * @param walletId target wallet
     * @param amount   amount to credit
     * @param paymentOrderId correlated payment for audit
     * @param description ledger entry description
     */
    void credit(String walletId, Money amount, java.util.UUID paymentOrderId, String description);

    /**
     * Returns true if the wallet exists and is in an active state.
     */
    boolean walletExists(String walletId);

    /**
     * Retrieves an active reservation by ID.
     */
    Optional<WalletReservation> findReservation(java.util.UUID reservationId);
}
