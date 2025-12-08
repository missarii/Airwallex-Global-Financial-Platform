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

    // -- additional reservation tests are appended here --

}
