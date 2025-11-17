package com.airwallex.payment.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Objects;

/**
 * Immutable value object representing a monetary amount in a specific currency.
 *
 * <p>Internally stores the amount as a {@link BigDecimal} at the currency's default
 * fraction digits precision. Arithmetic operations return new {@code Money} instances.
 * All instances are immutable and safe for use across threads.
 *
 * <p>BIAN alignment: corresponds to the Amount / CurrencyCode BOM attributes used
 * across Payment Instruction, Payment Order, and Settlement service domains.
 *
 * @param amount   the monetary amount (non-null, non-negative)
 * @param currency the ISO 4217 currency (non-null)
 */
public record Money(BigDecimal amount, Currency currency) {

    // ─── Canonical constructor ────────────────────────────────────────────────

    public Money {
        Objects.requireNonNull(amount, "amount must not be null");
        Objects.requireNonNull(currency, "currency must not be null");
        if (amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Monetary amount cannot be negative: " + amount);
        }
        // Normalise scale to currency's default fraction digits
        amount = amount.setScale(currency.getDefaultFractionDigits(), RoundingMode.HALF_EVEN);
    }

    // ─── Factory methods ──────────────────────────────────────────────────────

    /**
     * Creates a {@code Money} from a string currency code and a {@link BigDecimal} amount.
     */
    public static Money of(BigDecimal amount, String currencyCode) {
        return new Money(amount, Currency.getInstance(currencyCode));
    }

    /**
     * Creates a {@code Money} from a string currency code and a long representing
     * the amount in major units (e.g. dollars, not cents).
     */
    public static Money of(long majorUnits, String currencyCode) {
        return new Money(BigDecimal.valueOf(majorUnits), Currency.getInstance(currencyCode));
    }

    /**
     * Creates zero-value money in the given currency.
     */
    public static Money zero(String currencyCode) {
        return new Money(BigDecimal.ZERO, Currency.getInstance(currencyCode));
    }

    // ─── Arithmetic ───────────────────────────────────────────────────────────

    /**
     * Returns a new {@code Money} whose amount is this + other.
     * Currencies must match.
     */
    public Money add(Money other) {
        assertSameCurrency(other);
        return new Money(this.amount.add(other.amount), this.currency);
    }

    /**
     * Returns a new {@code Money} whose amount is this - other.
     * Currencies must match. Throws if result would be negative.
     */
    public Money subtract(Money other) {
        assertSameCurrency(other);
        BigDecimal result = this.amount.subtract(other.amount);
        if (result.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Subtraction would produce negative money: " + this + " - " + other);
        }
        return new Money(result, this.currency);
    }

    /**
     * Returns a new {@code Money} whose amount is this × scalar.
     */
    public Money multiply(BigDecimal scalar) {
        return new Money(
                this.amount.multiply(scalar)
                           .setScale(currency.getDefaultFractionDigits(), RoundingMode.HALF_EVEN),
                this.currency);
    }

    /**
     * Converts this money to another currency using the provided rate.
     *
     * @param targetCurrency target ISO 4217 currency code
     * @param rate           exchange rate (target per unit of this currency)
     */
    public Money convert(String targetCurrency, BigDecimal rate) {
        Objects.requireNonNull(rate, "rate must not be null");
        if (rate.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Exchange rate must be positive: " + rate);
        }
        return Money.of(this.amount.multiply(rate), targetCurrency);
    }

    // ─── Comparison helpers ────────────────────────────────────────────────────

    public boolean isGreaterThan(Money other) {
        assertSameCurrency(other);
        return this.amount.compareTo(other.amount) > 0;
    }

    public boolean isGreaterThanOrEqualTo(Money other) {
        assertSameCurrency(other);
        return this.amount.compareTo(other.amount) >= 0;
    }

    public boolean isLessThan(Money other) {
        assertSameCurrency(other);
        return this.amount.compareTo(other.amount) < 0;
    }

    public boolean isZero() {
        return this.amount.compareTo(BigDecimal.ZERO) == 0;
    }

    // ─── Utilities ────────────────────────────────────────────────────────────

    public String currencyCode() {
        return currency.getCurrencyCode();
    }

    /** Returns amount in minor units (e.g. cents for USD). */
    public long toMinorUnits() {
        int scale = currency.getDefaultFractionDigits();
        return amount.movePointRight(scale).setScale(0, RoundingMode.HALF_EVEN).longValueExact();
    }

    private void assertSameCurrency(Money other) {
        if (!this.currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "Currency mismatch: " + this.currency + " vs " + other.currency);
        }
    }

    @Override
    public String toString() {
        return currency.getCurrencyCode() + " " + amount.toPlainString();
    }
}
