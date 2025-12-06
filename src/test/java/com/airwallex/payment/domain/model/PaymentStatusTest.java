package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentStatusTest {

    @Test
    @DisplayName("Terminal states cannot be left")
    void identifiesTerminalStates() {
        assertTrue(PaymentStatus.SETTLED.isTerminal());
        assertTrue(PaymentStatus.FAILED.isTerminal());
        assertTrue(PaymentStatus.CANCELLED.isTerminal());
        assertTrue(PaymentStatus.REVERSED.isTerminal());
        assertTrue(PaymentStatus.EXPIRED.isTerminal());
        assertFalse(PaymentStatus.INITIATED.isTerminal());
        assertFalse(PaymentStatus.EXECUTING.isTerminal());
    }

    @Test
    @DisplayName("Active states cover the whole happy path")
    void identifiesActiveStates() {
        PaymentStatus[] active = {
            PaymentStatus.INITIATED, PaymentStatus.VALIDATING, PaymentStatus.VALIDATED,
            PaymentStatus.AUTHORISING, PaymentStatus.AUTHORISED, PaymentStatus.EXECUTING,
            PaymentStatus.SENT, PaymentStatus.SETTLING
        };
        for (PaymentStatus status : active) {
            assertTrue(status.isActive(), status + " should be active");
        }
        assertFalse(PaymentStatus.SETTLED.isActive());
    }

    @Test
    @DisplayName("Only pre-execution states are cancellable")
    void identifiesCancellableStates() {
        assertTrue(PaymentStatus.INITIATED.isCancellable());
        assertTrue(PaymentStatus.VALIDATED.isCancellable());
        assertTrue(PaymentStatus.AUTHORISED.isCancellable());
        assertFalse(PaymentStatus.SENT.isCancellable());
        assertFalse(PaymentStatus.SETTLED.isCancellable());
    }

    // -- additional status tests are appended here --

}
