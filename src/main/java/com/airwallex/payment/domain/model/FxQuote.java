package com.airwallex.payment.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Immutable value object representing a locked Foreign Exchange rate quote.
 *
 * <p>When FX is required for a payment, the FX Service issues a quote with a
 * guaranteed rate valid until {@code expiresAt}. The orchestrator locks the rate
 * before executing the payment to prevent slippage.
 *
 * <p>BIAN alignment: Currency Exchange Service Domain — FX Rate Quote BOM.
 *
 * @param quoteId         unique identifier for this FX quote (used to lock/execute)
 * @param sourceCurrency  ISO 4217 code of the debit currency
 * @param targetCurrency  ISO 4217 code of the credit currency
 * @param interBankRate   mid-market (interbank) rate at quote time
 * @param clientRate      rate offered to the client (interbank + Airwallex margin)
 * @param fxMarginPercent margin charged by Airwallex (basis points / 100)
 * @param sourceAmount    amount in source currency being converted
 * @param targetAmount    resulting amount in target currency at clientRate
 * @param expiresAt       rate lock expiry timestamp
 * @param lockedAt        timestamp when the rate was locked (null = not yet locked)
 */
public record FxQuote(
        UUID quoteId,
        String sourceCurrency,
        String targetCurrency,
        BigDecimal interBankRate,
        BigDecimal clientRate,
        BigDecimal fxMarginPercent,
        Money sourceAmount,
        Money targetAmount,
        Instant expiresAt,
        Instant lockedAt
) {

    public boolean isLocked() {
        return lockedAt != null;
    }

    public boolean isExpired() {
        return Instant.now().isAfter(expiresAt);
    }

    public boolean isValid() {
        return isLocked() && !isExpired();
    }

    /** Returns a new FxQuote with the lockedAt timestamp set to now. */
    public FxQuote lock() {
        if (isExpired()) {
            throw new IllegalStateException("Cannot lock an expired FX quote: " + quoteId);
        }
        return new FxQuote(quoteId, sourceCurrency, targetCurrency,
                interBankRate, clientRate, fxMarginPercent,
                sourceAmount, targetAmount, expiresAt, Instant.now());
    }
}
