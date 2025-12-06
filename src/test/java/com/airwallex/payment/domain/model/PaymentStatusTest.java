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

    @Test
    @DisplayName("Happy-path transitions are permitted")
    void allowsHappyPathTransitions() {
        assertDoesNotThrow(() -> PaymentStatus.INITIATED.assertCanTransitionTo(PaymentStatus.VALIDATING));
        assertDoesNotThrow(() -> PaymentStatus.VALIDATING.assertCanTransitionTo(PaymentStatus.VALIDATED));
        assertDoesNotThrow(() -> PaymentStatus.VALIDATED.assertCanTransitionTo(PaymentStatus.AUTHORISING));
        assertDoesNotThrow(() -> PaymentStatus.AUTHORISING.assertCanTransitionTo(PaymentStatus.AUTHORISED));
        assertDoesNotThrow(() -> PaymentStatus.AUTHORISED.assertCanTransitionTo(PaymentStatus.EXECUTING));
        assertDoesNotThrow(() -> PaymentStatus.EXECUTING.assertCanTransitionTo(PaymentStatus.SENT));
        assertDoesNotThrow(() -> PaymentStatus.SENT.assertCanTransitionTo(PaymentStatus.SETTLING));
        assertDoesNotThrow(() -> PaymentStatus.SETTLING.assertCanTransitionTo(PaymentStatus.SETTLED));
    }

    @Test
    @DisplayName("Any active state may fail")
    void allowsFailureFromActiveStates() {
        assertDoesNotThrow(() -> PaymentStatus.AUTHORISING.assertCanTransitionTo(PaymentStatus.FAILED));
        assertDoesNotThrow(() -> PaymentStatus.SENT.assertCanTransitionTo(PaymentStatus.FAILED));
    }

    @Test
    @DisplayName("Skipped transitions are rejected with a descriptive message")
    void rejectsIllegalTransitions() {
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> PaymentStatus.INITIATED.assertCanTransitionTo(PaymentStatus.SETTLED));
        assertTrue(failure.getMessage().contains("Illegal payment status transition"));
        assertThrows(IllegalStateException.class,
                () -> PaymentStatus.SETTLED.assertCanTransitionTo(PaymentStatus.FAILED));
    }

    @Test
    @DisplayName("Only a settled payment can be reversed")
    void allowsReversalOnlyFromSettled() {
        assertDoesNotThrow(() -> PaymentStatus.SETTLED.assertCanTransitionTo(PaymentStatus.REVERSED));
        assertThrows(IllegalStateException.class,
                () -> PaymentStatus.CANCELLED.assertCanTransitionTo(PaymentStatus.REVERSED));
    }



}
