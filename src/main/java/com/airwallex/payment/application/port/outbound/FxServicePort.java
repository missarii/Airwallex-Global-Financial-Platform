package com.airwallex.payment.application.port.outbound;

import com.airwallex.payment.domain.model.FxQuote;
import com.airwallex.payment.domain.model.Money;

import java.util.Optional;
import java.util.UUID;

/**
 * Outbound port: FX Service adapter interface.
 *
 * <p>Provides FX quote creation, rate locking, and execution capabilities.
 * Concrete implementations connect to Airwallex's FX pricing engine.
 *
 * <p>BIAN alignment: Currency Exchange Service Domain.
 */
public interface FxServicePort {

    /**
     * Requests a new FX rate quote for the given source amount and target currency.
     *
     * @param sourceAmount   amount to convert
     * @param targetCurrency ISO 4217 target currency code
     * @return a fresh, unlocked FX quote valid for a short TTL
     */
    FxQuote getQuote(Money sourceAmount, String targetCurrency);

    /**
     * Locks the provided quote, guaranteeing the rate for the expiry window.
     *
     * @param quoteId the quote to lock
     * @return the locked FX quote (same amounts, lockedAt set)
     */
    FxQuote lockQuote(UUID quoteId);

    /**
     * Executes the FX conversion using a previously locked quote.
     * Debits source currency and credits target currency.
     *
     * @param quoteId the locked quote to execute
     * @return the resulting target-currency Money
     */
    Money executeConversion(UUID quoteId);

    /**
     * Cancels a locked quote (compensation step in Saga).
     *
     * @param quoteId the quote to cancel
     */
    void cancelQuote(UUID quoteId);

    /**
     * Retrieves an existing quote by ID if it still exists and is not expired.
     */
    Optional<FxQuote> findQuote(UUID quoteId);
}
