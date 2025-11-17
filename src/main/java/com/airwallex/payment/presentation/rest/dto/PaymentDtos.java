package com.airwallex.payment.presentation.rest.dto;

import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.domain.model.PaymentStatus;
import com.airwallex.payment.domain.model.PaymentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class PaymentDtos {

    public record InitiatePaymentRequest(
            @NotBlank String clientReference,
            @NotNull PaymentType paymentType,
            @NotBlank String sourceWalletId,
            String destinationWalletId,
            String destinationAccountToken,
            String destinationBankCode,
            String destinationCountry,
            String beneficiaryName,
            @NotNull BigDecimal amount,
            @NotBlank String currency,
            String destinationCurrency,
            String purposeCode,
            String description
    ) {}

    public record PaymentResponse(
            UUID paymentId,
            UUID sagaId,
            String idempotencyKey,
            String clientReference,
            PaymentStatus status,
            PaymentType paymentType,
            Money sourceAmount,
            Money destinationAmount,
            Money totalFee,
            boolean fxRequired,
            String selectedRail,
            String railReference,
            Instant createdAt,
            Instant updatedAt,
            Instant executedAt,
            Instant settledAt,
            String failureReason
    ) {
        public static PaymentResponse fromDomain(PaymentOrder order) {
            return new PaymentResponse(
                    order.getId(),
                    order.getSagaId(),
                    order.getIdempotencyKey(),
                    order.getClientReference(),
                    order.getStatus(),
                    order.getPaymentType(),
                    order.getSourceAmount(),
                    order.getDestinationAmount(),
                    order.getTotalFee(),
                    order.isFxRequired(),
                    order.getSelectedRail(),
                    order.getRailReference(),
                    order.getCreatedAt(),
                    order.getUpdatedAt(),
                    order.getExecutedAt(),
                    order.getSettledAt(),
                    order.getFailureReason()
            );
        }
    }
}
