package com.airwallex.payment.domain.model;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Generates human-readable, collision-resistant payment references of the
 * form {@code AWX-20251201-K7QM4T}. References are read back to customers
 * over support channels, so ambiguous characters are excluded.
 */
public final class PaymentReferenceGenerator {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final char[] ALPHABET =
            "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int SUFFIX_LENGTH = 6;
    private static final SecureRandom RANDOM = new SecureRandom();

    private PaymentReferenceGenerator() {
        // utility class
    }

    /** Generates a reference using the default {@code AWX} prefix. */
    public static String next() {
        return next("AWX");
    }

    // -- additional generator behaviour is appended here --
}
