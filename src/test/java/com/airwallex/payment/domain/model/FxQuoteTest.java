package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class FxQuoteTest {

    private static FxQuote quote(Instant expiresAt) {
        return new FxQuote(
                UUID.randomUUID(), "AUD", "USD",
                new BigDecimal("0.6600"), new BigDecimal("0.6633"), new BigDecimal("0.005"),
                Money.of(1000, "AUD"), Money.of(new BigDecimal("663.30"), "USD"),
                expiresAt, null);
    }

    @Test
    @DisplayName("A fresh quote is unlocked and therefore not usable yet")
    void freshQuoteIsUnlocked() {
        FxQuote fresh = quote(Instant.now().plusSeconds(60));
        assertFalse(fresh.isLocked());
        assertFalse(fresh.isExpired());
        assertFalse(fresh.isValid());
    }

    @Test
    @DisplayName("Locking marks the quote valid")
    void lockingMarksQuoteValid() {
        FxQuote locked = quote(Instant.now().plusSeconds(60)).lock();
        assertTrue(locked.isLocked());
        assertNotNull(locked.lockedAt());
        assertTrue(locked.isValid());
    }

    @Test
    @DisplayName("An expired quote cannot be locked")
    void expiredQuoteCannotBeLocked() {
        FxQuote expired = quote(Instant.now().minusSeconds(5));
        assertTrue(expired.isExpired());
        assertThrows(IllegalStateException.class, expired::lock);
    }

    @Test
    @DisplayName("Locking preserves amounts, rates and currencies")
    void lockingPreservesAmountsAndRates() {
        FxQuote locked = quote(Instant.now().plusSeconds(60)).lock();
        assertEquals(Money.of(1000, "AUD"), locked.sourceAmount());
        assertEquals(Money.of(new BigDecimal("663.30"), "USD"), locked.targetAmount());
        assertEquals(new BigDecimal("0.6633"), locked.clientRate());
        assertEquals(new BigDecimal("0.6600"), locked.interBankRate());
        assertEquals("AUD", locked.sourceCurrency());
        assertEquals("USD", locked.targetCurrency());
    }



}
