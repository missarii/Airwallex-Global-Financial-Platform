package com.airwallex.payment.infrastructure.rail;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SwiftRailAdapterTest {

    private final SwiftRailAdapter adapter = new SwiftRailAdapter();

    private static PaymentRailPort.RailSubmissionCommand command() {
        return new PaymentRailPort.RailSubmissionCommand(
                UUID.randomUUID(), "CLIENT-REF", "AUD", "PHP", 350_000L, "TOKEN-9",
                "BOPIPHMM", "PH", "Beneficiary", "10001", "Cross-border payout", null);
    }

    @Test
    @DisplayName("Submissions return a lower-case UETR reference")
    void submitReturnsUetr() {
        PaymentRailPort.RailSubmissionResult result = adapter.submit(command());
        assertEquals(PaymentRailPort.RailSubmissionStatus.ACCEPTED, result.status());
        String uetr = result.railReference();
        assertEquals(36, uetr.length());
        assertEquals(uetr.toLowerCase(), uetr);
    }

    @Test
    @DisplayName("SWIFT supports any destination with a country code")
    void supportsAnyCorridor() {
        assertTrue(adapter.supports("AUD", "PHP", "PH"));
        assertFalse(adapter.supports("AUD", "PHP", "  "));
        assertFalse(adapter.supports("AUD", "PHP", null));
    }

    @Test
    @DisplayName("SWIFT supports gpi recall requests")
    void recallIsSupported() {
        assertEquals("SWIFT", adapter.railId());
        assertTrue(adapter.recall("uetr-value", "duplicate payment"));
    }

    @Test
    @DisplayName("SWIFT payments report an in-transit status")
    void queryStatusReportsInTransit() {
        PaymentRailPort.RailStatusResult status = adapter.queryStatus("uetr-value");
        assertEquals(PaymentRailPort.RailPaymentStatus.IN_PROGRESS, status.status());
        assertTrue(status.statusDetail().contains("in transit"));
    }

    @Test
    @DisplayName("The SWIFT circuit-breaker fallback reports an error")
    void fallbackReportsError() {
        PaymentRailPort.RailSubmissionResult fallback = adapter.submitFallback(
                command(), new RuntimeException("swift gateway timeout"));
        assertEquals(PaymentRailPort.RailSubmissionStatus.ERROR, fallback.status());
        assertNull(fallback.railReference());
        assertTrue(fallback.statusDetail().contains("unavailable"));
    }


}
