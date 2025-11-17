package com.airwallex.payment.application.saga;

import com.airwallex.payment.application.port.outbound.*;
import com.airwallex.payment.domain.event.PaymentDomainEvent;
import com.airwallex.payment.domain.exception.SanctionsScreeningFailedException;
import com.airwallex.payment.domain.model.*;
import com.airwallex.payment.infrastructure.persistence.PaymentOrderMapper;
import com.airwallex.payment.infrastructure.persistence.repository.PaymentOrderRepository;
import com.airwallex.payment.infrastructure.persistence.repository.WalletReservationRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Payment Saga Orchestrator.
 *
 * <p>Implements the Saga pattern for the distributed payment execution flow.
 * Each step in the Saga is:
 * <ol>
 *   <li>VALIDATE — beneficiary, limits, sanctions, AML</li>
 *   <li>AUTHORISE — reserve funds + lock FX rate</li>
 *   <li>EXECUTE — select rail and submit</li>
 *   <li>SETTLE — finalise ledger on confirmation</li>
 * </ol>
 *
 * <p>Compensation steps are called in reverse order on any failure.
 * The Saga coordinates across multiple services but does NOT use
 * distributed transactions — each step is local + events.
 *
 * <p>BIAN alignment: Payment Execution Service Domain — Process Manager.
 */
@Service
public class PaymentSagaOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(PaymentSagaOrchestrator.class);

    private final PaymentOrderRepository      paymentRepository;
    private final WalletReservationRepository reservationRepository;
    private final PaymentOrderMapper          mapper;
    private final WalletServicePort           walletService;
    private final FxServicePort               fxService;
    private final List<PaymentRailPort>       railAdapters;
    private final ComplianceServicePort       complianceService;
    private final DomainEventPublisher        eventPublisher;
    private final PaymentRoutingService       routingService;
    private final FeeCalculationService       feeCalculationService;
    private final MeterRegistry               meterRegistry;

    public PaymentSagaOrchestrator(
            PaymentOrderRepository paymentRepository,
            WalletReservationRepository reservationRepository,
            PaymentOrderMapper mapper,
            WalletServicePort walletService,
            FxServicePort fxService,
            List<PaymentRailPort> railAdapters,
            ComplianceServicePort complianceService,
            DomainEventPublisher eventPublisher,
            PaymentRoutingService routingService,
            FeeCalculationService feeCalculationService,
            MeterRegistry meterRegistry) {
        this.paymentRepository    = paymentRepository;
        this.reservationRepository = reservationRepository;
        this.mapper               = mapper;
        this.walletService        = walletService;
        this.fxService            = fxService;
        this.railAdapters         = railAdapters;
        this.complianceService    = complianceService;
        this.eventPublisher       = eventPublisher;
        this.routingService       = routingService;
        this.feeCalculationService = feeCalculationService;
        this.meterRegistry        = meterRegistry;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Step 1: Validate
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Validates the payment order: runs compliance checks, sanctions screening,
     * and AML velocity checks. Updates order to VALIDATED on success.
     *
     * @param paymentId the payment to validate
     */
    @Transactional
    @CircuitBreaker(name = "complianceService", fallbackMethod = "validateFallback")
    public void validate(UUID paymentId) {
        Timer.Sample sample = Timer.start(meterRegistry);
        log.info("Saga.validate started for paymentId={}", paymentId);

        PaymentOrder order = loadOrder(paymentId);
        order.startValidation();
        saveOrder(order);

        try {
            // Sanctions screening
            ComplianceServicePort.ScreeningRequest screenReq = buildScreeningRequest(order);
            ComplianceServicePort.ScreeningResult  screenRes = complianceService.screenPayment(screenReq);

            if (!screenRes.cleared()) {
                throw new SanctionsScreeningFailedException(
                        paymentId.toString(), screenRes.provider());
            }

            // AML velocity check
            ComplianceServicePort.AmlResult amlResult = complianceService.checkAml(
                    order.getCustomerId(),
                    order.getSourceAmount().toMinorUnits(),
                    order.getSourceAmount().currencyCode());

            order.completeValidation(screenRes.cleared(), amlResult.cleared());
            saveOrder(order);

            eventPublisher.publish(new PaymentDomainEvent.PaymentValidated(
                    paymentId, order.getCustomerId(),
                    screenRes.cleared(), amlResult.cleared(), Instant.now()));

            sample.stop(meterRegistry.timer("saga.validate.success"));
            log.info("Saga.validate completed paymentId={}", paymentId);

        } catch (SanctionsScreeningFailedException ex) {
            compensate_validate(order, "Sanctions screening blocked: " + ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            compensate_validate(order, "Validation error: " + ex.getMessage());
            throw ex;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Step 2: Authorise — Reserve funds + Lock FX
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Reserves funds in the source wallet and locks an FX rate if required.
     * Updates order to AUTHORISED on success.
     *
     * @param paymentId the payment to authorise
     */
    @Transactional
    public void authorise(UUID paymentId) {
        Timer.Sample sample = Timer.start(meterRegistry);
        log.info("Saga.authorise started for paymentId={}", paymentId);

        PaymentOrder order = loadOrder(paymentId);
        order.startAuthorisation();
        saveOrder(order);

        try {
            // Calculate fees
            Money totalFee = feeCalculationService.calculateTotalFee(order);

            // Create wallet reservation (includes fee amount)
            Money reserveAmount = order.getSourceAmount().add(totalFee);
            WalletReservation reservation = WalletReservation.create(
                    order.getSource().walletId(),
                    paymentId,
                    reserveAmount,
                    Instant.now().plus(24, ChronoUnit.HOURS));
            walletService.reserveFunds(reservation);

            // FX quote + lock if cross-currency
            FxQuote lockedFx = null;
            if (isCrossCurrencyPayment(order)) {
                FxQuote quote = fxService.getQuote(
                        order.getSourceAmount(),
                        order.getDestination().countryCode() != null
                                ? order.getDestinationAmount().currencyCode()
                                : order.getSourceAmount().currencyCode());
                lockedFx = fxService.lockQuote(quote.quoteId());

                eventPublisher.publish(new PaymentDomainEvent.FxRateLocked(
                        paymentId, order.getCustomerId(),
                        lockedFx.quoteId(), lockedFx.sourceCurrency(),
                        lockedFx.targetCurrency(),
                        lockedFx.clientRate().toPlainString(),
                        lockedFx.lockedAt(), lockedFx.expiresAt(), Instant.now()));
            }

            order.completeAuthorisation(lockedFx, totalFee);
            saveOrder(order);

            eventPublisher.publish(new PaymentDomainEvent.PaymentAuthorised(
                    paymentId, order.getCustomerId(),
                    reservation.reservationId().toString(),
                    lockedFx != null, Instant.now()));

            sample.stop(meterRegistry.timer("saga.authorise.success"));
            log.info("Saga.authorise completed paymentId={}", paymentId);

        } catch (Exception ex) {
            compensate_authorise(order, "Authorisation error: " + ex.getMessage());
            throw ex;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Step 3: Execute — Select rail + Submit
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Selects the optimal payment rail and submits the payment.
     * Updates order to SENT on rail acceptance.
     *
     * @param paymentId the payment to execute
     */
    @Transactional
    @Retry(name = "railSubmission")
    public void execute(UUID paymentId) {
        Timer.Sample sample = Timer.start(meterRegistry);
        log.info("Saga.execute started for paymentId={}", paymentId);

        PaymentOrder order = loadOrder(paymentId);

        // Execute FX conversion if required (before rail submission)
        if (order.isFxRequired() && order.getFxQuote() != null) {
            fxService.executeConversion(order.getFxQuote().quoteId());
            log.info("FX conversion executed paymentId={} quoteId={}",
                    paymentId, order.getFxQuote().quoteId());
        }

        // Select optimal rail
        PaymentRailPort rail = routingService.selectRail(order, railAdapters);
        order.startExecution(rail.railId());
        saveOrder(order);

        eventPublisher.publish(new PaymentDomainEvent.PaymentExecuting(
                paymentId, order.getCustomerId(), rail.railId(), Instant.now()));

        try {
            // Submit to rail
            PaymentRailPort.RailSubmissionCommand cmd = buildRailCommand(order);
            PaymentRailPort.RailSubmissionResult result = rail.submit(cmd);

            if (result.status() == PaymentRailPort.RailSubmissionStatus.REJECTED ||
                result.status() == PaymentRailPort.RailSubmissionStatus.ERROR) {
                throw new RuntimeException("Rail rejected payment: " + result.statusDetail());
            }

            order.markSent(result.railReference());
            saveOrder(order);

            eventPublisher.publish(new PaymentDomainEvent.PaymentSent(
                    paymentId, order.getCustomerId(),
                    result.railReference(), rail.railId(), Instant.now()));

            sample.stop(meterRegistry.timer("saga.execute.success",
                    "rail", rail.railId()));
            log.info("Saga.execute completed paymentId={} rail={} ref={}",
                    paymentId, rail.railId(), result.railReference());

        } catch (Exception ex) {
            compensate_execute(order, "Execution error: " + ex.getMessage());
            throw ex;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Step 4: Settle — Finalise ledger
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Handles a settlement confirmation from the rail (via event/webhook).
     * Finalises ledger movements and marks the payment SETTLED.
     *
     * @param paymentId the payment being settled
     */
    @Transactional
    public void settle(UUID paymentId) {
        Timer.Sample sample = Timer.start(meterRegistry);
        log.info("Saga.settle started for paymentId={}", paymentId);

        PaymentOrder order = loadOrder(paymentId);
        order.startSettlement();
        saveOrder(order);

        try {
            // Settle the reservation (moves funds out of wallet)
            Optional<WalletReservation> reservation =
                    walletService.findReservation(getActiveReservationId(paymentId));
            if (reservation.isPresent()) {
                walletService.settleReservation(
                        reservation.get().reservationId(),
                        order.getDestination().walletId());
            }

            // Credit destination wallet (for internal transfers)
            if (order.getDestination().isInternal()) {
                walletService.credit(
                        order.getDestination().walletId(),
                        order.getDestinationAmount(),
                        paymentId,
                        "Settlement credit for payment " + order.getClientReference());
            }

            order.completeSettlement();
            saveOrder(order);

            eventPublisher.publish(new PaymentDomainEvent.PaymentSettled(
                    paymentId, order.getCustomerId(),
                    order.getClientReference(),
                    order.getSourceAmount().currencyCode(),
                    order.getSourceAmount().toMinorUnits(),
                    order.getDestinationAmount().currencyCode(),
                    order.getDestinationAmount().toMinorUnits(),
                    order.getRailReference(),
                    order.getSettledAt(), Instant.now()));

            meterRegistry.counter("saga.payments.settled",
                    "rail", order.getSelectedRail(),
                    "currency", order.getSourceAmount().currencyCode()).increment();

            sample.stop(meterRegistry.timer("saga.settle.success"));
            log.info("Saga.settle completed paymentId={}", paymentId);

        } catch (Exception ex) {
            log.error("Saga.settle failed paymentId={}", paymentId, ex);
            order.fail("Settlement finalisation error: " + ex.getMessage());
            saveOrder(order);
            throw ex;
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Compensation steps (called in reverse on failure)
    // ─────────────────────────────────────────────────────────────────────────

    private void compensate_validate(PaymentOrder order, String reason) {
        log.warn("Saga compensation [validate] for paymentId={}: {}", order.getId(), reason);
        order.fail(reason);
        saveOrder(order);
        publishFailed(order, reason, "VALIDATING");
    }

    private void compensate_authorise(PaymentOrder order, String reason) {
        log.warn("Saga compensation [authorise] for paymentId={}: {}", order.getId(), reason);
        // Release any reservation that may have been created
        try {
            walletService.findReservation(getActiveReservationId(order.getId()))
                    .ifPresent(r -> walletService.releaseReservation(r.reservationId()));
        } catch (Exception e) {
            log.error("Failed to release reservation during compensation paymentId={}",
                    order.getId(), e);
        }
        // Cancel FX lock if applicable
        if (order.getFxQuote() != null && order.getFxQuote().isLocked()) {
            try { fxService.cancelQuote(order.getFxQuote().quoteId()); }
            catch (Exception e) { log.error("Failed to cancel FX quote during compensation", e); }
        }
        order.fail(reason);
        saveOrder(order);
        publishFailed(order, reason, "AUTHORISING");
    }

    private void compensate_execute(PaymentOrder order, String reason) {
        log.warn("Saga compensation [execute] for paymentId={}: {}", order.getId(), reason);
        // Release reservation
        try {
            walletService.findReservation(getActiveReservationId(order.getId()))
                    .ifPresent(r -> walletService.releaseReservation(r.reservationId()));
        } catch (Exception e) {
            log.error("Failed to release reservation during execute compensation", e);
        }
        order.fail(reason);
        saveOrder(order);
        publishFailed(order, reason, "EXECUTING");
    }

    /** Fallback for compliance circuit breaker — treat as pending for manual review. */
    public void validateFallback(UUID paymentId, Exception ex) {
        log.error("Compliance circuit breaker open for paymentId={} — scheduling retry", paymentId, ex);
        // In production, this would schedule a retry or route to manual review queue
        compensate_validate(loadOrder(paymentId), "Compliance service unavailable — circuit open");
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Private helpers
    // ─────────────────────────────────────────────────────────────────────────

    private PaymentOrder loadOrder(UUID paymentId) {
        return paymentRepository.findByIdForUpdate(paymentId)
                .map(mapper::toDomain)
                .orElseThrow(() -> new RuntimeException("Payment not found: " + paymentId));
    }

    private void saveOrder(PaymentOrder order) {
        paymentRepository.findById(order.getId()).ifPresentOrElse(
                entity -> {
                    mapper.updateEntity(entity, order);
                    paymentRepository.save(entity);
                },
                () -> paymentRepository.save(mapper.toEntity(order))
        );
    }

    private UUID getActiveReservationId(UUID paymentId) {
        return reservationRepository.findActiveReservationForPayment(paymentId)
                .map(e -> e.getId())
                .orElse(null);
    }

    private boolean isCrossCurrencyPayment(PaymentOrder order) {
        String srcCcy = order.getSourceAmount().currencyCode();
        String dstCcy = order.getDestinationAmount().currencyCode();
        return !srcCcy.equals(dstCcy);
    }

    private ComplianceServicePort.ScreeningRequest buildScreeningRequest(PaymentOrder order) {
        return new ComplianceServicePort.ScreeningRequest(
                order.getId().toString(),
                order.getSource().displayName(),
                order.getSource().countryCode(),
                order.getDestination().accountToken(),
                order.getDestination().displayName(),
                order.getDestination().countryCode(),
                order.getDestination().bankCode(),
                order.getSourceAmount().currencyCode(),
                order.getSourceAmount().toMinorUnits(),
                order.getPurposeCode()
        );
    }

    private PaymentRailPort.RailSubmissionCommand buildRailCommand(PaymentOrder order) {
        return new PaymentRailPort.RailSubmissionCommand(
                order.getId(),
                order.getClientReference(),
                order.getSourceAmount().currencyCode(),
                order.getDestinationAmount().currencyCode(),
                order.getDestinationAmount().toMinorUnits(),
                order.getDestination().accountToken(),
                order.getDestination().bankCode(),
                order.getDestination().countryCode(),
                order.getDestination().displayName(),
                order.getPurposeCode(),
                order.getDescription(),
                null  // IP address injected at API layer if needed
        );
    }

    private void publishFailed(PaymentOrder order, String reason, String prevStatus) {
        eventPublisher.publish(new PaymentDomainEvent.PaymentFailed(
                order.getId(), order.getCustomerId(), reason, prevStatus, Instant.now()));
    }
}
