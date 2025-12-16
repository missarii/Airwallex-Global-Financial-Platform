package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CurrencyPairTest {

    @Test
    @DisplayName("Both legs are normalised to upper case")
    void normalisesLegs() {
        CurrencyPair pair = new CurrencyPair("usd", " aud ");
        assertEquals("USD", pair.base());
        assertEquals("AUD", pair.quote());
        assertEquals("USD/AUD", pair.toString());
        assertFalse(pair.isSameCurrency());
    }

    @Test
    @DisplayName("Same-currency pairs are detected")
    void detectsSameCurrency() {
        assertTrue(new CurrencyPair("eur", "EUR").isSameCurrency());
    }

    // -- additional pair tests are appended here --
}
