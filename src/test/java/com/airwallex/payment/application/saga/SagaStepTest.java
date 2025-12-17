package com.airwallex.payment.application.saga;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SagaStepTest {

    @Test
    @DisplayName("Steps are declared in execution order")
    void declaresExecutionOrder() {
        assertArrayEquals(
                new SagaStep[]{SagaStep.VALIDATE, SagaStep.AUTHORISE, SagaStep.EXECUTE, SagaStep.SETTLE},
                SagaStep.values());
    }

    @Test
    @DisplayName("Settlement is the only non-compensable step")
    void identifiesCompensableSteps() {
        assertTrue(SagaStep.VALIDATE.isCompensable());
        assertTrue(SagaStep.AUTHORISE.isCompensable());
        assertTrue(SagaStep.EXECUTE.isCompensable());
        assertFalse(SagaStep.SETTLE.isCompensable());
    }

    @Test
    @DisplayName("Compensation runs in reverse order")
    void compensationRunsInReverse() {
        assertArrayEquals(
                new SagaStep[]{SagaStep.SETTLE, SagaStep.EXECUTE, SagaStep.AUTHORISE, SagaStep.VALIDATE},
                SagaStep.compensationOrder());
    }
}
