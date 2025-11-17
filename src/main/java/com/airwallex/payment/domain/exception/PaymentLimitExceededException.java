package com.airwallex.payment.domain.exception;

/**
 * Thrown when a payment violates a configured limit
 * (velocity, single-transaction, cumulative daily/monthly).
 */
public class PaymentLimitExceededException extends RuntimeException {

    private final String limitType;
    private final String detail;

    public PaymentLimitExceededException(String limitType, String detail) {
        super("Payment limit exceeded [" + limitType + "]: " + detail);
        this.limitType = limitType;
        this.detail    = detail;
    }

    public String getLimitType() { return limitType; }
    public String getDetail()    { return detail; }
}
