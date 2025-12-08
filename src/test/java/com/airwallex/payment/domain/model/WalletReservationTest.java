package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WalletReservationTest {

    @Test
    @DisplayName("A new reservation is active until it expires")
    void createsActiveReservation() {
        WalletReservation reservation = WalletReservation.create(
                "W-100", UUID.randomUUID(), Money.of(250, "USD"),
                Instant.now().plusSeconds(900));
        assertNotNull(reservation.reservationId());
        assertEquals(WalletReservation.ReservationStatus.ACTIVE, reservation.status());
        assertTrue(reservation.isActive());
        assertNull(reservation.releasedAt());
    }

    @Test
    @DisplayName("Releasing returns the funds to the wallet")
    void releaseMarksReservationReleased() {
        WalletReservation reservation = WalletReservation.create(
                "W-100", UUID.randomUUID(), Money.of(100, "USD"),
                Instant.now().plusSeconds(60));
        WalletReservation released = reservation.release();
        assertEquals(WalletReservation.ReservationStatus.RELEASED, released.status());
        assertNotNull(released.releasedAt());
        assertFalse(released.isActive());
        assertEquals(reservation.reservationId(), released.reservationId());
    }

    @Test
    @DisplayName("Settling consumes the hold")
    void settleMarksReservationSettled() {
        WalletReservation reservation = WalletReservation.create(
                "W-100", UUID.randomUUID(), Money.of(75, "AUD"),
                Instant.now().plusSeconds(60));
        WalletReservation settled = reservation.settle();
        assertEquals(WalletReservation.ReservationStatus.SETTLED, settled.status());
        assertFalse(settled.isActive());
    }

    @Test
    @DisplayName("An elapsed expiry window deactivates the hold")
    void expiredReservationIsInactive() {
        WalletReservation reservation = WalletReservation.create(
                "W-100", UUID.randomUUID(), Money.of(10, "USD"),
                Instant.now().minusSeconds(1));
        assertEquals(WalletReservation.ReservationStatus.ACTIVE, reservation.status());
        assertFalse(reservation.isActive());
    }


}
