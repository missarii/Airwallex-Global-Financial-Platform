package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentTypeTest {

    @Test
    @DisplayName("External rails are flagged as external")
    void flagsExternalRails() {
        assertTrue(PaymentType.LOCAL_RAIL.isExternal());
        assertTrue(PaymentType.SWIFT.isExternal());
        assertTrue(PaymentType.CARD_PAYOUT.isExternal());
    }

    @Test
    @DisplayName("Internal flows are not flagged as external")
    void flagsInternalFlows() {
        assertFalse(PaymentType.INTERNAL_WALLET.isExternal());
        assertFalse(PaymentType.BULK_BATCH.isExternal());
        assertFalse(PaymentType.INBOUND_SETTLEMENT.isExternal());
        assertFalse(PaymentType.REVERSAL.isExternal());
    }

    // -- additional payment-type tests are appended here --
}
