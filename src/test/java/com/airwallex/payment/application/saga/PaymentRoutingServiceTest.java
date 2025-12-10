package com.airwallex.payment.application.saga;

import com.airwallex.payment.application.port.outbound.PaymentRailPort;
import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.domain.model.PaymentParty;
import com.airwallex.payment.domain.model.PaymentType;
import com.airwallex.payment.infrastructure.rail.InternalRailAdapter;
import com.airwallex.payment.infrastructure.rail.LocalRailAdapter;
import com.airwallex.payment.infrastructure.rail.SwiftRailAdapter;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PaymentRoutingServiceTest {

    private final PaymentRoutingService routingService = new PaymentRoutingService();
    private final InternalRailAdapter internalRail = new InternalRailAdapter();
    private final LocalRailAdapter localRail = new LocalRailAdapter();
    private final SwiftRailAdapter swiftRail = new SwiftRailAdapter();

    private static PaymentOrder order(PaymentType type, String currency, String destCountry) {
        PaymentParty source = new PaymentParty("CUST-1", "Sender", "W-100", null, null,
                "AU", PaymentParty.AccountType.WALLET);
        PaymentParty destination = new PaymentParty("CUST-2", "Beneficiary", null, "TOKEN-1",
                "BANKAU2S", destCountry, PaymentParty.AccountType.CHECKING);
        return PaymentOrder.initiate("IDEM-" + type, "REF-" + type, type, source, destination,
                Money.of(new BigDecimal("100.00"), currency), "10001", "Routing", "CUST-1");
    }

    @Test
    @DisplayName("Internal wallet payments always use the internal rail")
    void selectsInternalRailForWalletTransfers() {
        PaymentOrder order = order(PaymentType.INTERNAL_WALLET, "AUD", "AU");
        PaymentRailPort selected = routingService.selectRail(order,
                List.of(internalRail, localRail, swiftRail));
        assertEquals("INTERNAL", selected.railId());
    }

    @Test
    @DisplayName("Explicit SWIFT requests use the SWIFT rail")
    void selectsSwiftForExplicitSwiftPayments() {
        PaymentOrder order = order(PaymentType.SWIFT, "AUD", "PH");
        PaymentRailPort selected = routingService.selectRail(order,
                List.of(internalRail, localRail, swiftRail));
        assertEquals("SWIFT", selected.railId());
    }

    @Test
    @DisplayName("Local rails are used when no faster option is registered")
    void selectsLocalRailWhenOnlyLocalIsAvailable() {
        PaymentOrder order = order(PaymentType.LOCAL_RAIL, "AUD", "AU");
        PaymentRailPort selected = routingService.selectRail(order,
                List.of(internalRail, localRail));
        assertEquals("LOCAL_RAIL", selected.railId());
    }

    @Test
    @DisplayName("SWIFT is used when no local rail covers the corridor")
    void fallsBackToSwiftForUnsupportedCorridors() {
        PaymentOrder order = order(PaymentType.LOCAL_RAIL, "AUD", "ZZ");
        PaymentRailPort selected = routingService.selectRail(order,
                List.of(internalRail, localRail, swiftRail));
        assertEquals("SWIFT", selected.railId());
    }

    @Test
    @DisplayName("Routing fails when no rail supports the corridor")
    void failsWhenNoRailSupportsCorridor() {
        PaymentOrder order = order(PaymentType.LOCAL_RAIL, "AUD", "ZZ");
        List<PaymentRailPort> rails = List.of(internalRail, localRail);
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> routingService.selectRail(order, rails));
        assertTrue(failure.getMessage().contains("No rail available"));
    }

    @Test
    @DisplayName("Internal payments fail when the internal rail is missing")
    void failsWhenInternalRailMissing() {
        PaymentOrder order = order(PaymentType.INTERNAL_WALLET, "AUD", "AU");
        List<PaymentRailPort> rails = List.of(localRail, swiftRail);
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> routingService.selectRail(order, rails));
        assertTrue(failure.getMessage().contains("INTERNAL rail not registered"));
    }

    @Test
    @DisplayName("Explicit SWIFT payments fail when the corridor is unsupported")
    void failsWhenSwiftUnavailableForCorridor() {
        PaymentOrder order = order(PaymentType.SWIFT, "AUD", null);
        List<PaymentRailPort> rails = List.of(internalRail, swiftRail);
        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> routingService.selectRail(order, rails));
        assertTrue(failure.getMessage().contains("SWIFT rail not available"));
    }



}
