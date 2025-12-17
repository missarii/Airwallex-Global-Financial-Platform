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

    @Test
    @DisplayName("Inversion swaps the legs")
    void inversionSwapsLegs() {
        CurrencyPair pair = new CurrencyPair("AUD", "USD");
        assertEquals(new CurrencyPair("USD", "AUD"), pair.inverse());
        assertEquals("USD", pair.inverse().base());
        assertEquals("AUD", pair.inverse().quote());
    }

    @Test
    @DisplayName("Compact BASE/QUOTE notation is parsed")
    void parsesCompactNotation() {
        CurrencyPair pair = CurrencyPair.parse("gbp/usd");
        assertEquals("GBP", pair.base());
        assertEquals("USD", pair.quote());
    }

    @Test
    @DisplayName("Invalid legs and notation are rejected")
    void rejectsInvalidInput() {
        assertThrows(NullPointerException.class, () -> new CurrencyPair(null, "USD"));
        assertThrows(IllegalArgumentException.class, () -> new CurrencyPair("US", "USD"));
        assertThrows(IllegalArgumentException.class, () -> new CurrencyPair("XYZ", "USD"));
        assertThrows(IllegalArgumentException.class, () -> CurrencyPair.parse("USD"));
    }


}
