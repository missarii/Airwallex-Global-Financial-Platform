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

    // -- additional status tests are appended here --
}
