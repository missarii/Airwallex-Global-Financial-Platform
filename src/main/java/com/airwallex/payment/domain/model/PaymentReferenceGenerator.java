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

    /**
     * Generates a reference with a caller-supplied prefix (for example a
     * partner code such as {@code ONS} for Onsolve-managed tenants).
     */
    public static String next(String prefix) {
        String normalised = prefix == null ? "" : prefix.trim().toUpperCase(Locale.ROOT);
        if (normalised.isEmpty()) {
            throw new IllegalArgumentException("prefix must not be blank");
        }
        StringBuilder reference = new StringBuilder(normalised)
                .append('-')
                .append(LocalDate.now().format(DATE))
                .append('-');
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            reference.append(ALPHABET[RANDOM.nextInt(ALPHABET.length)]);
        }
        return reference.toString();
    }

    /**
     * Returns true when the value matches the generated reference format.
     * Used to reject free-text support input before a database lookup.
     */
    public static boolean isValid(String reference) {
        if (reference == null) {
            return false;
        }
        String[] parts = reference.trim().split("-");
        if (parts.length != 3) {
            return false;
        }
        if (parts[0].length() < 2 || parts[0].length() > 8) {
            return false;
        }
        if (parts[1].length() != 8 || parts[2].length() != SUFFIX_LENGTH) {
            return false;
        }
        for (char c : parts[1].toCharArray()) {
            if (!Character.isDigit(c)) {
                return false;
            }
        }
        return true;
    }


}
