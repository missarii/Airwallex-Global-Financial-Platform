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

    @Test
    @DisplayName("Multiplication rounds half-even")
    void multipliesWithHalfEvenRounding() {
        assertEquals(Money.of(new BigDecimal("3.33"), "USD"),
                Money.of(10, "USD").multiply(new BigDecimal("0.333")));
    }

    @Test
    @DisplayName("Conversion applies the supplied rate")
    void convertsUsingSuppliedRate() {
        Money converted = Money.of(100, "USD").convert("AUD", new BigDecimal("1.52"));
        assertEquals(Money.of(new BigDecimal("152.00"), "AUD"), converted);
    }

    @Test
    @DisplayName("Non-positive conversion rates are rejected")
    void rejectsNonPositiveRate() {
        Money usd = Money.of(1, "USD");
        assertThrows(IllegalArgumentException.class, () -> usd.convert("AUD", BigDecimal.ZERO));
    }

    @Test
    @DisplayName("Minor units honour zero-decimal currencies")
    void toMinorUnitsForZeroDecimalCurrency() {
        assertEquals(1000L, Money.of(1000, "JPY").toMinorUnits());
    }

    @Test
    @DisplayName("Minor units honour two-decimal currencies")
    void toMinorUnitsForTwoDecimalCurrency() {
        assertEquals(1050L, Money.of(new BigDecimal("10.50"), "USD").toMinorUnits());
    }

    @Test
    @DisplayName("Negative amounts are rejected while zero is allowed")
    void rejectsNegativeAmountAndDetectsZero() {
        assertThrows(IllegalArgumentException.class,
                () -> Money.of(new BigDecimal("-1"), "USD"));
        assertTrue(Money.zero("USD").isZero());
        assertEquals("USD 0.00", Money.zero("USD").toString());
    }



}
