package com.airwallex.payment.infrastructure.rail;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LocalRailAdapterTest {

    private final LocalRailAdapter adapter = new LocalRailAdapter();

    private static PaymentRailPort.RailSubmissionCommand command(UUID paymentId, String country) {
        return new PaymentRailPort.RailSubmissionCommand(
                paymentId, "CLIENT-REF", "AUD", "AUD", 10_000L, "TOKEN-1", "BANKAU2S",
                country, "Beneficiary", "10001", "Local payout", null);
    }

    @Test
    @DisplayName("Submissions use the country-specific network prefix")
    void submitUsesCountryPrefix() {
        PaymentRailPort.RailSubmissionResult australia = adapter.submit(command(UUID.randomUUID(), "AU"));
        assertEquals(PaymentRailPort.RailSubmissionStatus.ACCEPTED, australia.status());
        assertTrue(australia.railReference().startsWith("NPP-"));
        assertTrue(adapter.submit(command(UUID.randomUUID(), "GB"))
                .railReference().startsWith("FPS-"));
    }

    @Test
    @DisplayName("Same-currency corridors in supported countries are accepted")
    void supportsSupportedCorridors() {
        assertTrue(adapter.supports("AUD", "AUD", "AU"));
        assertTrue(adapter.supports("GBP", "GBP", "GB"));
        assertTrue(adapter.supports("EUR", "EUR", "DE"));
    }

    @Test
    @DisplayName("Unsupported countries and currency pairs are rejected")
    void rejectsUnsupportedCorridors() {
        assertFalse(adapter.supports("AUD", "AUD", "ZZ"));
        assertFalse(adapter.supports("AUD", "USD", "AU"));
        assertFalse(adapter.supports("AUD", "AUD", null));
    }

    @Test
    @DisplayName("Local rails report in-progress confirmations")
    void queryStatusReportsInProgress() {
        PaymentRailPort.RailStatusResult status = adapter.queryStatus("NPP-ABCDEF12");
        assertEquals(PaymentRailPort.RailPaymentStatus.IN_PROGRESS, status.status());
    }

    @Test
    @DisplayName("Instant local rails do not support recall")
    void recallIsNotSupported() {
        assertEquals("LOCAL_RAIL", adapter.railId());
        assertFalse(adapter.recall("NPP-ABCDEF12", "duplicate"));
    }

    @Test
    @DisplayName("The circuit-breaker fallback reports a technical error")
    void fallbackReportsError() {
        PaymentRailPort.RailSubmissionResult fallback = adapter.submitFallback(
                command(UUID.randomUUID(), "AU"), new RuntimeException("timeout"));
        assertEquals(PaymentRailPort.RailSubmissionStatus.ERROR, fallback.status());
        assertNull(fallback.railReference());
        assertTrue(fallback.statusDetail().contains("circuit open"));
    }



}
