package com.airwallex.payment.domain.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class PaymentOrderTest {

    @Test
    @DisplayName("Initiate payment order successfully without FX requirement")
    void initiatePaymentOrder_NoFx() {
        PaymentParty source = new PaymentParty("CUST-100", "Wallet Sender", "W-100", null, null, "US", PaymentParty.AccountType.WALLET);
        PaymentParty dest = new PaymentParty("CUST-200", "Wallet Receiver", "W-200", null, null, "US", PaymentParty.AccountType.WALLET);

        PaymentOrder order = PaymentOrder.initiate(
                "IDEM-1001",
                "CLIENT-REF-001",
                PaymentType.INTERNAL_WALLET,
                source,
                dest,
                Money.of(new BigDecimal("100.00"), "USD"),
                "10000",
                "Invoice Payment",
                "CUST-100"
        );

        assertNotNull(order.getId());
        assertEquals(PaymentStatus.INITIATED, order.getStatus());
        assertFalse(order.isFxRequired());
        assertEquals(new BigDecimal("100.00"), order.getSourceAmount().amount());
    }

    @Test
    @DisplayName("Transition order state valid progression")
    void transitionState_Valid() {
        PaymentParty source = new PaymentParty("CUST-100", "Wallet Sender", "W-100", null, null, "US", PaymentParty.AccountType.WALLET);
        PaymentParty dest = new PaymentParty("CUST-200", "Account Receiver", null, "TOKEN-99", "BANKUS", "US", PaymentParty.AccountType.CHECKING);

        PaymentOrder order = PaymentOrder.initiate(
                "IDEM-1002",
                "CLIENT-REF-002",
                PaymentType.LOCAL_RAIL,
                source,
                dest,
                Money.of(new BigDecimal("500.00"), "USD"),
                "10000",
                "Transfer",
                "CUST-100"
        );

        order.startValidation();
        assertEquals(PaymentStatus.VALIDATING, order.getStatus());

        order.completeValidation(true, true);
        assertEquals(PaymentStatus.VALIDATED, order.getStatus());
        assertTrue(order.isSanctionsCleared());
        assertTrue(order.isAmlCleared());

        order.startAuthorisation();
        assertEquals(PaymentStatus.AUTHORISING, order.getStatus());

        order.completeAuthorisation(null, Money.of(new BigDecimal("1.50"), "USD"));
        assertEquals(PaymentStatus.AUTHORISED, order.getStatus());

        order.startExecution("LOCAL_FPS");
        assertEquals(PaymentStatus.EXECUTING, order.getStatus());
        assertEquals("LOCAL_FPS", order.getSelectedRail());

        order.markSent("RAIL-REF-999");
        assertEquals(PaymentStatus.SENT, order.getStatus());
        assertEquals("RAIL-REF-999", order.getRailReference());

        order.startSettlement();
        assertEquals(PaymentStatus.SETTLING, order.getStatus());

        order.completeSettlement();
        assertEquals(PaymentStatus.SETTLED, order.getStatus());
    }
}
