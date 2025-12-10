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

    @Test
    @DisplayName("A tokenised bank account party is external")
    void detectsExternalAccountParty() {
        PaymentParty party = new PaymentParty("CUST-2", "Beneficiary", null, "TOKEN-1",
                "BANKAU2S", "AU", PaymentParty.AccountType.CHECKING);
        assertFalse(party.isInternal());
    }

    @Test
    @DisplayName("A party without a wallet is never internal")
    void missingWalletIsNotInternal() {
        PaymentParty party = new PaymentParty(null, null, null, null, null,
                "US", PaymentParty.AccountType.SAVINGS);
        assertFalse(party.isInternal());
    }

    @Test
    @DisplayName("Account types round-trip through valueOf")
    void accountTypesRoundTrip() {
        for (PaymentParty.AccountType type : PaymentParty.AccountType.values()) {
            assertEquals(type, PaymentParty.AccountType.valueOf(type.name()));
        }
        assertEquals(4, PaymentParty.AccountType.values().length);
    }


}
