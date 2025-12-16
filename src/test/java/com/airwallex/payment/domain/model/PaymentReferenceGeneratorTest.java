package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class PaymentReferenceGeneratorTest {

    @Test
    @DisplayName("Generated references use the AWX prefix and today's date")
    void generatesReferenceWithDefaultPrefix() {
        String reference = PaymentReferenceGenerator.next();
        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        assertTrue(reference.startsWith("AWX-" + today + "-"));
        assertEquals(19, reference.length());
    }

    @Test
    @DisplayName("Generated references are unique")
    void generatesUniqueReferences() {
        Set<String> references = new HashSet<>();
        for (int i = 0; i < 500; i++) {
            references.add(PaymentReferenceGenerator.next());
        }
        assertEquals(500, references.size());
    }

    @Test
    @DisplayName("A custom prefix is normalised to upper case")
    void supportsCustomPrefix() {
        String reference = PaymentReferenceGenerator.next("ons");
        assertTrue(reference.startsWith("ONS-"));
    }

    @Test
    @DisplayName("Blank prefixes are rejected")
    void rejectsBlankPrefix() {
        assertThrows(IllegalArgumentException.class,
                () -> PaymentReferenceGenerator.next("   "));
    }

    @Test
    @DisplayName("Only well-formed references validate")
    void validatesReferenceFormat() {
        assertTrue(PaymentReferenceGenerator.isValid(PaymentReferenceGenerator.next()));
        assertFalse(PaymentReferenceGenerator.isValid(null));
        assertFalse(PaymentReferenceGenerator.isValid("AWX-2025-ABCDEF"));
        assertFalse(PaymentReferenceGenerator.isValid("AWX-20251201-ABC"));
        assertFalse(PaymentReferenceGenerator.isValid("AWX-2025AB01-ABCDEF"));
        assertFalse(PaymentReferenceGenerator.isValid("NOT_A_REFERENCE"));
    }


}
