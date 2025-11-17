package com.airwallex.payment.presentation.rest;

import com.airwallex.payment.application.port.inbound.InitiatePaymentUseCase;
import com.airwallex.payment.application.port.inbound.PaymentQueryUseCase;
import com.airwallex.payment.domain.model.Money;
import com.airwallex.payment.domain.model.PaymentOrder;
import com.airwallex.payment.presentation.rest.dto.PaymentDtos.InitiatePaymentRequest;
import com.airwallex.payment.presentation.rest.dto.PaymentDtos.PaymentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v2/payments")
@Tag(name = "Payment Instruction API", description = "BIAN-aligned endpoints for initiating and querying payment orders")
public class PaymentController {

    private final InitiatePaymentUseCase initiatePaymentUseCase;
    private final PaymentQueryUseCase paymentQueryUseCase;

    public PaymentController(InitiatePaymentUseCase initiatePaymentUseCase,
                             PaymentQueryUseCase paymentQueryUseCase) {
        this.initiatePaymentUseCase = initiatePaymentUseCase;
        this.paymentQueryUseCase = paymentQueryUseCase;
    }

    @PostMapping
    @Operation(summary = "Initiate a Payment Instruction", description = "Submits a new real-time payment instruction into the Airwallex payment pipeline.")
    @ApiResponse(responseCode = "202", description = "Payment accepted and processing initiated")
    public ResponseEntity<PaymentResponse> initiatePayment(
            @RequestHeader("X-Idempotency-Key") String idempotencyKey,
            @RequestHeader(value = "X-Customer-Id", defaultValue = "CUST-DEFAULT") String customerId,
            @Valid @RequestBody InitiatePaymentRequest request) {

        InitiatePaymentUseCase.InitiatePaymentCommand command = new InitiatePaymentUseCase.InitiatePaymentCommand(
                idempotencyKey,
                request.clientReference(),
                request.paymentType(),
                request.sourceWalletId(),
                request.destinationWalletId(),
                request.destinationAccountToken(),
                request.destinationBankCode(),
                request.destinationCountry(),
                request.beneficiaryName(),
                Money.of(request.amount(), request.currency()),
                request.destinationCurrency() != null ? request.destinationCurrency() : request.currency(),
                request.purposeCode(),
                request.description(),
                customerId,
                null
        );

        PaymentOrder order = initiatePaymentUseCase.initiate(command);
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(PaymentResponse.fromDomain(order));
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get Payment Order Status", description = "Queries current status and details of a payment by ID.")
    public ResponseEntity<PaymentResponse> getPayment(
            @PathVariable UUID paymentId,
            @RequestHeader(value = "X-Customer-Id", defaultValue = "CUST-DEFAULT") String customerId) {
        PaymentOrder order = paymentQueryUseCase.getById(paymentId, customerId);
        return ResponseEntity.ok(PaymentResponse.fromDomain(order));
    }

    @GetMapping("/by-idempotency/{idempotencyKey}")
    @Operation(summary = "Get Payment by Idempotency Key", description = "Retrieves existing payment instruction using client idempotency key.")
    public ResponseEntity<PaymentResponse> getPaymentByIdempotencyKey(
            @PathVariable String idempotencyKey,
            @RequestHeader(value = "X-Customer-Id", defaultValue = "CUST-DEFAULT") String customerId) {
        PaymentOrder order = paymentQueryUseCase.getByIdempotencyKey(idempotencyKey, customerId);
        return ResponseEntity.ok(PaymentResponse.fromDomain(order));
    }
}
