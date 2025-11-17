package com.airwallex.payment.domain.exception;

/**
 * Thrown when a payment fails sanctions screening.
 */
public class SanctionsScreeningFailedException extends RuntimeException {

    private final String paymentId;
    private final String screeningProvider;

    public SanctionsScreeningFailedException(String paymentId, String screeningProvider) {
        super("Sanctions screening blocked payment " + paymentId
              + " via provider: " + screeningProvider);
        this.paymentId         = paymentId;
        this.screeningProvider = screeningProvider;
    }

    public String getPaymentId()         { return paymentId; }
    public String getScreeningProvider() { return screeningProvider; }
}
