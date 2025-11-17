package com.airwallex.payment.application.saga;

import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.domain.model.PaymentType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Fee calculation service.
 *
 * <p>Calculates the total fee for a payment based on:
 * <ul>
 *   <li>Platform fee (percentage of amount)</li>
 *   <li>Rail fee (fixed or variable depending on rail)</li>
 *   <li>FX margin (embedded in the FX rate — not a separate fee deduction)</li>
 * </ul>
 *
 * <p>BIAN alignment: Fee pricing within the Payment Order BOM (Finance/Charges).
 */
@Service
public class FeeCalculationService {

    /** Platform service fee as a percentage (e.g. 0.005 = 0.5%). */
    @Value("${airwallex.fees.platform-percent:0.005}")
    private BigDecimal platformFeePercent;

    /** Fixed rail fee for SWIFT in AUD (example). */
    @Value("${airwallex.fees.swift-fixed-aud:15.00}")
    private BigDecimal swiftFixedFeeAud;

    /** Fixed rail fee for local rails in AUD. */
    @Value("${airwallex.fees.local-fixed-aud:0.50}")
    private BigDecimal localFixedFeeAud;

    /**
     * Calculates the total fee to reserve alongside the payment amount.
     *
     * @param order the payment order (pre-authorisation state)
     * @return the total fee in the source currency
     */
    public Money calculateTotalFee(PaymentOrder order) {
        String currency = order.getSourceAmount().currencyCode();

        // Platform fee (percentage)
        BigDecimal platformFee = order.getSourceAmount().amount()
                .multiply(platformFeePercent);

        // Rail fee (fixed — in production this would be in the source currency)
        BigDecimal railFee = switch (order.getPaymentType()) {
            case SWIFT          -> swiftFixedFeeAud;  // simplified; real system converts to source CCY
            case LOCAL_RAIL     -> localFixedFeeAud;
            case INTERNAL_WALLET-> BigDecimal.ZERO;
            default             -> BigDecimal.ZERO;
        };

        BigDecimal totalFee = platformFee.add(railFee);
        return Money.of(totalFee, currency);
    }
}
