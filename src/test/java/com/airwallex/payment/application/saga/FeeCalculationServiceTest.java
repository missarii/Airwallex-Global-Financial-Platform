package com.airwallex.payment.application.saga;

import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.domain.model.PaymentParty;
import com.airwallex.payment.domain.model.PaymentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class FeeCalculationServiceTest {

    private FeeCalculationService feeService;

    @BeforeEach
    void setUp() {
        feeService = new FeeCalculationService();
        ReflectionTestUtils.setField(feeService, "platformFeePercent", new BigDecimal("0.005"));
        ReflectionTestUtils.setField(feeService, "swiftFixedFeeAud", new BigDecimal("15.00"));
        ReflectionTestUtils.setField(feeService, "localFixedFeeAud", new BigDecimal("0.50"));
    }

    private static PaymentOrder order(PaymentType type, String amount) {
        PaymentParty source = new PaymentParty("CUST-1", "Sender", "W-100", null, null,
                "AU", PaymentParty.AccountType.WALLET);
        PaymentParty destination = new PaymentParty("CUST-2", "Beneficiary", "W-200", null, null,
                "AU", PaymentParty.AccountType.WALLET);
        return PaymentOrder.initiate("IDEM-" + type, "REF-" + type, type, source, destination,
                Money.of(new BigDecimal(amount), "AUD"), "10001", "Fee test", "CUST-1");
    }

    @Test
    @DisplayName("Internal wallet transfers incur only the platform fee")
    void internalWalletFeeIsPlatformOnly() {
        Money fee = feeService.calculateTotalFee(order(PaymentType.INTERNAL_WALLET, "1000.00"));
        assertEquals(Money.of(new BigDecimal("5.00"), "AUD"), fee);
    }

    @Test
    @DisplayName("SWIFT payments add the fixed correspondent fee")
    void swiftFeeAddsFixedRailFee() {
        Money fee = feeService.calculateTotalFee(order(PaymentType.SWIFT, "1000.00"));
        assertEquals(Money.of(new BigDecimal("20.00"), "AUD"), fee);
    }

    @Test
    @DisplayName("Local rail payments add the fixed local fee")
    void localRailFeeAddsFixedRailFee() {
        Money fee = feeService.calculateTotalFee(order(PaymentType.LOCAL_RAIL, "100.00"));
        assertEquals(Money.of(new BigDecimal("1.00"), "AUD"), fee);
    }

    @Test
    @DisplayName("A zero amount yields a zero fee in the source currency")
    void zeroAmountYieldsZeroFee() {
        Money fee = feeService.calculateTotalFee(order(PaymentType.INTERNAL_WALLET, "0.00"));
        assertTrue(fee.isZero());
        assertEquals("AUD", fee.currencyCode());
    }



}
