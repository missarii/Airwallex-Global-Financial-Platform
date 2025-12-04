package com.airwallex.payment.domain.model;

import java.util.Currency;
import java.util.Locale;
import java.util.Objects;

/**
 * Immutable, ordered currency pair (base / quote) used by the FX service
 * and by rail capability checks.
 *
 * <p>Both legs are validated against the JDK ISO 4217 registry so an
 * unknown code fails fast at the domain boundary.
 */
public record CurrencyPair(String base, String quote) {

    public CurrencyPair {
        base = normalise(base, "base");
        quote = normalise(quote, "quote");
    }

    private static String normalise(String code, String leg) {
        Objects.requireNonNull(code, leg + " currency is required");
        String upper = code.trim().toUpperCase(Locale.ROOT);
        if (upper.length() != 3) {
            throw new IllegalArgumentException(
                    leg + " currency must be a 3-letter ISO 4217 code but was: " + code);
        }
        Currency.getInstance(upper);
        return upper;
    }

    /** Returns true when no conversion is required. */
    public boolean isSameCurrency() {
        return base.equals(quote);
    }

    /** Returns the inverse pair (quote / base). */
    public CurrencyPair inverse() {
        return new CurrencyPair(quote, base);
    }

    @Override
    public String toString() {
        return base + "/" + quote;
    }

    // -- additional pair behaviour is appended here --

}
