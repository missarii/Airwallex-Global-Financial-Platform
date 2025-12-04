package com.airwallex.payment.application.saga;

/**
 * The ordered steps of the payment Saga. Declaration order is significant:
 * compensation always runs in reverse order.
 */
public enum SagaStep {

    /** Step 1 — beneficiary, limits, sanctions and AML checks. */
    VALIDATE,

    /** Step 2 — reserve funds, lock an FX rate and calculate fees. */
    AUTHORISE,

    /** Step 3 — select a rail and submit the instruction. */
    EXECUTE,

    /** Step 4 — finalise ledger movements once the rail confirms. */
    SETTLE;

    /** Settlement is terminal — funds have already moved. */
    public boolean isCompensable() {
        return this != SETTLE;
    }

    /**
     * Returns the order in which compensation steps must run — the reverse
     * of the forward declaration order.
     */
    public static SagaStep[] compensationOrder() {
        SagaStep[] forward = values();
        SagaStep[] reversed = new SagaStep[forward.length];
        for (int i = 0; i < forward.length; i++) {
            reversed[i] = forward[forward.length - 1 - i];
        }
        return reversed;
    }

}
