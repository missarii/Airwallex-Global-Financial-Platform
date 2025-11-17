package com.airwallex.payment.application.port.outbound;

/**
 * Outbound port: Compliance / Sanctions screening adapter.
 *
 * <p>BIAN alignment: Supporting service domain — Risk Model / Compliance.
 */
public interface ComplianceServicePort {

    /**
     * Runs a sanctions / PEP screening check on the payer and payee.
     *
     * @param request screening request context
     * @return screening result
     */
    ScreeningResult screenPayment(ScreeningRequest request);

    /**
     * Runs an AML velocity check (frequency + amount thresholds).
     *
     * @param customerId the customer being checked
     * @param amountMinorUnits amount of the payment in minor units
     * @param currency ISO 4217 currency
     * @return AML result
     */
    AmlResult checkAml(String customerId, long amountMinorUnits, String currency);

    // ─── Records ──────────────────────────────────────────────────────────────

    record ScreeningRequest(
            String paymentId,
            String payerName,
            String payerCountry,
            String payeeAccountToken,
            String payeeName,
            String payeeCountry,
            String payeeBankCode,
            String currency,
            long   amountMinorUnits,
            String purposeCode
    ) {}

    record ScreeningResult(
            boolean cleared,
            String  riskLevel,    // LOW, MEDIUM, HIGH
            String  provider,
            String  detail
    ) {}

    record AmlResult(
            boolean cleared,
            String  triggeredRule,
            String  detail
    ) {}
}
