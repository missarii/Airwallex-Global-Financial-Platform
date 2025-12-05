package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {

    @Test
    @DisplayName("Normalises the amount to the currency fraction digits")
    void normalisesAmountToCurrencyScale() {
        Money money = Money.of(new BigDecimal("10.005"), "USD");
        assertEquals(new BigDecimal("10.00"), money.amount());
        assertEquals(2, money.amount().scale());
    }

    @Test
    @DisplayName("Adds amounts of the same currency")
    void addsAmountsOfTheSameCurrency() {
        Money total = Money.of(10, "USD").add(Money.of(5, "USD"));
        assertEquals(Money.of(15, "USD"), total);
    }

    @Test
    @DisplayName("Subtracting more than the balance is rejected")
    void rejectsNegativeSubtractionResult() {
        Money five = Money.of(5, "USD");
        Money ten = Money.of(10, "USD");
        assertThrows(IllegalArgumentException.class, () -> five.subtract(ten));
    }

    @Test
    @DisplayName("Arithmetic across currencies is rejected")
    void rejectsCurrencyMismatch() {
        Money usd = Money.of(1, "USD");
        Money aud = Money.of(1, "AUD");
        assertThrows(IllegalArgumentException.class, () -> usd.add(aud));
    }

    // -- additional money tests are appended here --

}
