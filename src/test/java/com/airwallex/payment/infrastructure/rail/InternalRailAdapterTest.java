package com.airwallex.payment.infrastructure.rail;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InternalRailAdapterTest {

    private final InternalRailAdapter adapter = new InternalRailAdapter();

    private static PaymentRailPort.RailSubmissionCommand command(UUID paymentId) {
        return new PaymentRailPort.RailSubmissionCommand(
                paymentId, "CLIENT-REF", "AUD", "AUD", 10_000L, null, null, null,
                "Wallet Beneficiary", "10001", "Internal transfer", null);
    }

    @Test
    @DisplayName("Submitting an internal transfer returns an internal reference")
    void submitReturnsInternalReference() {
        UUID paymentId = UUID.randomUUID();
        PaymentRailPort.RailSubmissionResult result = adapter.submit(command(paymentId));
        assertEquals(PaymentRailPort.RailSubmissionStatus.ACCEPTED, result.status());
        assertTrue(result.railReference().startsWith("INT-"));
        assertEquals(paymentId.toString().substring(0, 8).toUpperCase(),
                result.railReference().substring(4));
    }

    @Test
    @DisplayName("Internal transfers report themselves as settled")
    void queryStatusReportsSettled() {
        PaymentRailPort.RailStatusResult status = adapter.queryStatus("INT-ABCDEF12");
        assertEquals(PaymentRailPort.RailPaymentStatus.SETTLED, status.status());
        assertNotNull(status.updatedAt());
    }

    @Test
    @DisplayName("Internal transfers cannot be recalled")
    void recallIsNotSupported() {
        assertEquals("INTERNAL", adapter.railId());
        assertFalse(adapter.recall("INT-ABCDEF12", "customer request"));
    }

    @Test
    @DisplayName("The internal rail supports every currency corridor")
    void supportsAllCorridors() {
        assertTrue(adapter.supports("AUD", "AUD", "AU"));
        assertTrue(adapter.supports("USD", "EUR", null));
    }

}
