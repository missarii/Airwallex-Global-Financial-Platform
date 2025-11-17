package com.airwallex.payment.application.payment;

import com.airwallex.payment.application.port.inbound.InitiatePaymentUseCase;
import com.airwallex.payment.application.port.inbound.PaymentQueryUseCase;
import com.airwallex.payment.application.port.outbound.DomainEventPublisher;
import com.airwallex.payment.application.saga.PaymentSagaOrchestrator;
import com.airwallex.payment.domain.event.PaymentDomainEvent;
import com.airwallex.payment.domain.exception.IdempotencyConflictException;
import com.airwallex.payment.domain.exception.PaymentNotFoundException;
import com.airwallex.payment.domain.model.*;
import com.airwallex.payment.infrastructure.persistence.PaymentOrderMapper;
import com.airwallex.payment.infrastructure.persistence.entity.PaymentOrderEntity;
import com.airwallex.payment.infrastructure.persistence.repository.PaymentOrderRepository;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application service implementing payment initiation and query use-cases.
 *
 * <p>Implements both {@link InitiatePaymentUseCase} and {@link PaymentQueryUseCase}.
 * Handles idempotency checking, domain aggregate creation, persistence, and
 * asynchronously triggers the Saga orchestrator.
 *
 * <p>BIAN alignment: Payment Instruction Service Domain — Initiate, Retrieve operations.
 */
@Service
public class PaymentApplicationService
        implements InitiatePaymentUseCase, PaymentQueryUseCase {

    private static final Logger log = LoggerFactory.getLogger(PaymentApplicationService.class);

    private final PaymentOrderRepository  paymentRepository;
    private final PaymentOrderMapper      mapper;
    private final DomainEventPublisher    eventPublisher;
    private final PaymentSagaOrchestrator sagaOrchestrator;
    private final MeterRegistry           meterRegistry;

    public PaymentApplicationService(
            PaymentOrderRepository paymentRepository,
            PaymentOrderMapper mapper,
            DomainEventPublisher eventPublisher,
            PaymentSagaOrchestrator sagaOrchestrator,
            MeterRegistry meterRegistry) {
        this.paymentRepository = paymentRepository;
        this.mapper            = mapper;
        this.eventPublisher    = eventPublisher;
        this.sagaOrchestrator  = sagaOrchestrator;
        this.meterRegistry     = meterRegistry;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Initiate Payment Use-case
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional
    public PaymentOrder initiate(InitiatePaymentCommand command) {
        log.info("Initiating payment idempotencyKey={} customerId={}",
                command.idempotencyKey(), command.customerId());

        // ── Idempotency check ────────────────────────────────────────────────
        Optional<PaymentOrderEntity> existing =
                paymentRepository.findByIdempotencyKeyForUpdate(command.idempotencyKey());

        if (existing.isPresent()) {
            PaymentOrderEntity entity = existing.get();
            // Verify it's the same request (hash match)
            if (command.requestHash() != null
                    && entity.getRequestHash() != null
                    && !command.requestHash().equals(entity.getRequestHash())) {
                throw new IdempotencyConflictException(command.idempotencyKey());
            }
            log.info("Idempotent replay: returning existing payment id={}",
                    entity.getId());
            meterRegistry.counter("payments.idempotent.replay").increment();
            return mapper.toDomain(entity);
        }

        // ── Build source & destination parties ───────────────────────────────
        PaymentParty source = new PaymentParty(
                command.customerId(),
                null,
                command.sourceWalletId(),
                null, null, null,
                PaymentParty.AccountType.WALLET
        );

        PaymentParty destination = new PaymentParty(
                null,
                null,
                command.destinationWalletId(),
                command.destinationAccountToken(),
                command.destinationBankCode(),
                command.destinationCountry(),
                command.destinationWalletId() != null
                        ? PaymentParty.AccountType.WALLET
                        : PaymentParty.AccountType.CHECKING
        );

        // ── Create aggregate ─────────────────────────────────────────────────
        PaymentOrder order = PaymentOrder.initiate(
                command.idempotencyKey(),
                command.clientReference(),
                command.paymentType(),
                source,
                destination,
                command.sourceAmount(),
                command.purposeCode(),
                command.description(),
                command.customerId()
        );

        // ── Persist ──────────────────────────────────────────────────────────
        PaymentOrderEntity entity = mapper.toEntity(order);
        entity.setRequestHash(command.requestHash());
        if (command.destinationCurrency() != null) {
            entity.setDestCurrency(command.destinationCurrency());
        }
        paymentRepository.save(entity);

        // ── Publish initiated event (in same transaction via outbox) ─────────
        eventPublisher.publish(new PaymentDomainEvent.PaymentInitiated(
                order.getId(),
                order.getCustomerId(),
                order.getClientReference(),
                order.getIdempotencyKey(),
                order.getPaymentType().name(),
                command.sourceWalletId(),
                order.getSourceAmount().currencyCode(),
                command.destinationCurrency() != null
                        ? command.destinationCurrency()
                        : order.getSourceAmount().currencyCode(),
                order.getSourceAmount().toMinorUnits(),
                Instant.now()));

        // ── Async Saga trigger ────────────────────────────────────────────────
        triggerSagaAsync(order.getId());

        meterRegistry.counter("payments.initiated",
                "type", command.paymentType().name()).increment();

        log.info("Payment initiated id={} sagaId={}", order.getId(), order.getSagaId());
        return order;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Query Use-cases
    // ─────────────────────────────────────────────────────────────────────────

    @Override
    @Transactional(readOnly = true)
    public PaymentOrder getById(UUID paymentId, String customerId) {
        return paymentRepository.findById(paymentId)
                .filter(e -> customerId.equals(e.getCustomerId()))
                .map(mapper::toDomain)
                .orElseThrow(() -> new PaymentNotFoundException(paymentId));
    }

    @Override
    @Transactional(readOnly = true)
    public PaymentOrder getByIdempotencyKey(String idempotencyKey, String customerId) {
        return paymentRepository.findByIdempotencyKey(idempotencyKey)
                .filter(e -> customerId.equals(e.getCustomerId()))
                .map(mapper::toDomain)
                .orElseThrow(() -> new PaymentNotFoundException(idempotencyKey));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentOrder> listByCustomer(String customerId, int page, int size) {
        int safeSize = Math.min(size, 100);
        return paymentRepository
                .findByCustomerIdOrderByCreatedAtDesc(
                        customerId, PageRequest.of(page, safeSize))
                .stream()
                .map(mapper::toDomain)
                .collect(Collectors.toList());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Triggers the Saga validation step asynchronously after the transaction commits.
     * Using Spring's @Async so the API response returns before the Saga begins.
     * The Saga uses its own transactions.
     */
    @Async("sagaExecutor")
    public void triggerSagaAsync(UUID paymentId) {
        try {
            log.info("Triggering Saga validation for paymentId={}", paymentId);
            sagaOrchestrator.validate(paymentId);
            sagaOrchestrator.authorise(paymentId);
            sagaOrchestrator.execute(paymentId);
            // settle() is triggered by incoming settlement event, not inline
        } catch (Exception ex) {
            log.error("Saga failed for paymentId={}", paymentId, ex);
            // Failure is already recorded in the DB by the orchestrator's compensation
        }
    }
}
