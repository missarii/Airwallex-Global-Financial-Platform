package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PaymentPartyTest {

    @Test
    @DisplayName("A wallet party with no account token is internal")
    void detectsInternalWalletParty() {
        PaymentParty party = new PaymentParty("CUST-1", "Sender", "W-100", null, null,
                "AU", PaymentParty.AccountType.WALLET);
        assertTrue(party.isInternal());
    }

    // -- additional party tests are appended here --
}
