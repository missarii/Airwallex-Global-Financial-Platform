package com.airwallex.payment.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a fund reservation (authorization hold) against a wallet balance.
 *
 * <p>When a payment is authorised, an amount is reserved so it cannot be
 * double-spent. The reservation is released either on successful settlement
 * (funds move to destination) or on failure/cancellation.
 *
 * <p>BIAN alignment: Current Account / Wallet Service Domain — Balance Hold BOM.
 *
 * @param reservationId unique identifier
 * @param walletId      the wallet from which funds are reserved
 * @param paymentOrderId the payment this reservation belongs to
 * @param amount        the reserved monetary amount
 * @param status        lifecycle status of the reservation
 * @param createdAt     when the reservation was created
 * @param releasedAt    when the reservation was released (null = still active)
 * @param expiresAt     automatic expiry if the payment does not complete
 */
public record WalletReservation(
        UUID reservationId,
        String walletId,
        UUID paymentOrderId,
        Money amount,
        ReservationStatus status,
        Instant createdAt,
        Instant releasedAt,
        Instant expiresAt
) {

    public boolean isActive() {
        return status == ReservationStatus.ACTIVE && Instant.now().isBefore(expiresAt);
    }

    public WalletReservation release() {
        return new WalletReservation(reservationId, walletId, paymentOrderId,
                amount, ReservationStatus.RELEASED, createdAt, Instant.now(), expiresAt);
    }

    public WalletReservation settle() {
        return new WalletReservation(reservationId, walletId, paymentOrderId,
                amount, ReservationStatus.SETTLED, createdAt, Instant.now(), expiresAt);
    }

    public enum ReservationStatus {
        ACTIVE,    // funds are held
        RELEASED,  // released back to available balance (cancel / failure)
        SETTLED,   // consumed by successful settlement (funds moved out)
        EXPIRED    // auto-expired without settlement
    }

    public static WalletReservation create(String walletId, UUID paymentOrderId,
                                           Money amount, Instant expiresAt) {
        return new WalletReservation(
                UUID.randomUUID(), walletId, paymentOrderId, amount,
                ReservationStatus.ACTIVE, Instant.now(), null, expiresAt);
    }
}
