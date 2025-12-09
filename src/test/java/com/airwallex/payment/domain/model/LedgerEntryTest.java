package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LedgerEntryTest {

    @Test
    @DisplayName("Debit and credit factories set the entry type")
    void factoriesSetEntryType() {
        UUID paymentId = UUID.randomUUID();
        LedgerEntry debit = LedgerEntry.debit(paymentId, "W-1", Money.of(100, "USD"),
                new BigDecimal("500.00"), new BigDecimal("400.00"), "Payment debit");
        LedgerEntry credit = LedgerEntry.credit(paymentId, "W-2", Money.of(100, "USD"),
                new BigDecimal("0.00"), new BigDecimal("100.00"), "Payment credit");

        assertEquals(LedgerEntry.EntryType.DEBIT, debit.entryType());
        assertEquals(LedgerEntry.EntryType.CREDIT, credit.entryType());
        assertEquals(paymentId, debit.paymentOrderId());
    }

    @Test
    @DisplayName("Balances and timestamps are recorded")
    void recordsBalancesAndTimestamps() {
        LedgerEntry entry = LedgerEntry.debit(UUID.randomUUID(), "W-1", Money.of(50, "AUD"),
                new BigDecimal("150.00"), new BigDecimal("100.00"), "Payout");
        assertEquals(new BigDecimal("150.00"), entry.balanceBefore());
        assertEquals(new BigDecimal("100.00"), entry.balanceAfter());
        assertNotNull(entry.postedAt());
        assertNotNull(entry.valueDate());
        assertNotNull(entry.entryId());
    }

    @Test
    @DisplayName("Every entry receives a unique identifier")
    void everyEntryGetsUniqueId() {
        UUID paymentId = UUID.randomUUID();
        LedgerEntry first = LedgerEntry.credit(paymentId, "W-1", Money.of(1, "USD"),
                BigDecimal.ZERO, BigDecimal.ONE, "first");
        LedgerEntry second = LedgerEntry.credit(paymentId, "W-1", Money.of(1, "USD"),
                BigDecimal.ZERO, BigDecimal.ONE, "second");
        assertNotEquals(first.entryId(), second.entryId());
    }


}
