package com.airwallex.payment.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Immutable ledger entry representing a double-entry bookkeeping movement.
 *
 * <p>Every financial movement produces exactly two LedgerEntry records:
 * one DEBIT and one CREDIT, ensuring the double-entry invariant is maintained.
 * LedgerEntry records are immutable and represent the audit trail.
 *
 * <p>BIAN alignment: Current Account Service Domain — Account Ledger BOM.
 *
 * @param entryId        unique surrogate key
 * @param paymentOrderId correlated payment order
 * @param walletId       wallet affected by this entry
 * @param entryType      DEBIT or CREDIT
 * @param amount         monetary amount (always positive)
 * @param balanceBefore  wallet balance before this entry
 * @param balanceAfter   wallet balance after this entry
 * @param description    human-readable description
 * @param postedAt       when this entry was posted to the ledger
 * @param valueDate      effective value date for settlement purposes
 */
public record LedgerEntry(
        UUID entryId,
        UUID paymentOrderId,
        String walletId,
        EntryType entryType,
        Money amount,
        BigDecimal balanceBefore,
        BigDecimal balanceAfter,
        String description,
        Instant postedAt,
        Instant valueDate
) {

    public enum EntryType {
        DEBIT, CREDIT
    }

    public static LedgerEntry debit(UUID paymentOrderId, String walletId,
                                    Money amount, BigDecimal balanceBefore,
                                    BigDecimal balanceAfter, String description) {
        return new LedgerEntry(UUID.randomUUID(), paymentOrderId, walletId,
                EntryType.DEBIT, amount, balanceBefore, balanceAfter,
                description, Instant.now(), Instant.now());
    }

    public static LedgerEntry credit(UUID paymentOrderId, String walletId,
                                     Money amount, BigDecimal balanceBefore,
                                     BigDecimal balanceAfter, String description) {
        return new LedgerEntry(UUID.randomUUID(), paymentOrderId, walletId,
                EntryType.CREDIT, amount, balanceBefore, balanceAfter,
                description, Instant.now(), Instant.now());
    }
}
