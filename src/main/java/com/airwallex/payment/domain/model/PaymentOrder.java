package com.airwallex.payment.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Core aggregate root representing a Payment Order in the Airwallex system.
 *
 * <p>This aggregate owns the full payment lifecycle from client instruction
 * through to settlement or failure. It enforces all state-machine transitions
 * and encapsulates business invariants.
 *
 * <p>BIAN alignment: Payment Order Service Domain aggregate. Spans Payment
 * Instruction (capture), Payment Execution (orchestration), and Settlement
 * (confirmation) service domains.
 *
 * <p>Concurrency control: uses an {@code int version} field for JPA optimistic
 * locking ({@code @Version}). Any concurrent modification will cause a
 * {@code OptimisticLockingFailureException} which the application layer retries.
 */
public class PaymentOrder {

    // ─── Identity ─────────────────────────────────────────────────────────────

    /** Surrogate primary key. */
    private UUID id;

    /** Client-supplied idempotency key (unique per client per business day). */
    private String idempotencyKey;

    /** Client's own reference for this payment (displayed to end users). */
    private String clientReference;

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    private PaymentStatus status;
    private PaymentType   paymentType;
    private int           version;  // optimistic lock

    // ─── Parties ──────────────────────────────────────────────────────────────

    private PaymentParty source;
    private PaymentParty destination;

    // ─── Amounts ──────────────────────────────────────────────────────────────

    /** The amount the source wallet is debited (in source currency). */
    private Money sourceAmount;

    /** The amount the destination receives (in destination currency). */
    private Money destinationAmount;

    /** Total fees deducted (platform fee + rail fee). Expressed in source currency. */
    private Money totalFee;

    // ─── FX ───────────────────────────────────────────────────────────────────

    private boolean fxRequired;
    private FxQuote fxQuote;

    // ─── Rail ─────────────────────────────────────────────────────────────────

    /** Selected rail for execution (set by routing engine). */
    private String selectedRail;

    /** External rail's network reference (set after submission to rail). */
    private String railReference;

    // ─── Purpose & metadata ───────────────────────────────────────────────────

    private String purposeCode;
    private String description;
    private String customerId;

    // ─── Risk & compliance ────────────────────────────────────────────────────

    private BigDecimal riskScore;
    private boolean    sanctionsCleared;
    private boolean    amlCleared;

    // ─── Timestamps ───────────────────────────────────────────────────────────

    private Instant createdAt;
    private Instant updatedAt;
    private Instant executedAt;
    private Instant settledAt;
    private String  failureReason;

    // ─── Saga ─────────────────────────────────────────────────────────────────

    /** Saga instance identifier for correlation of distributed steps. */
    private UUID sagaId;

    // ─── Factory ──────────────────────────────────────────────────────────────

    /**
     * Creates a new PaymentOrder in INITIATED state.
     *
     * @param idempotencyKey  client-supplied idempotency key (must be unique)
     * @param clientReference client's own payment reference
     * @param paymentType     type / rail preference
     * @param source          payer party details
     * @param destination     payee party details
     * @param sourceAmount    amount to debit from source wallet
     * @param purposeCode     ISO payment purpose code
     * @param description     human-readable payment description
     * @param customerId      authenticated customer identifier
     */
    public static PaymentOrder initiate(
            String idempotencyKey,
            String clientReference,
            PaymentType paymentType,
            PaymentParty source,
            PaymentParty destination,
            Money sourceAmount,
            String purposeCode,
            String description,
            String customerId) {

        Objects.requireNonNull(idempotencyKey,  "idempotencyKey is required");
        Objects.requireNonNull(clientReference, "clientReference is required");
        Objects.requireNonNull(paymentType,     "paymentType is required");
        Objects.requireNonNull(source,          "source party is required");
        Objects.requireNonNull(destination,     "destination party is required");
        Objects.requireNonNull(sourceAmount,    "sourceAmount is required");
        Objects.requireNonNull(customerId,      "customerId is required");

        PaymentOrder order = new PaymentOrder();
        order.id              = UUID.randomUUID();
        order.sagaId          = UUID.randomUUID();
        order.idempotencyKey  = idempotencyKey;
        order.clientReference = clientReference;
        order.paymentType     = paymentType;
        order.source          = source;
        order.destination     = destination;
        order.sourceAmount    = sourceAmount;
        order.destinationAmount = sourceAmount; // updated after FX
        order.totalFee        = Money.zero(sourceAmount.currencyCode());
        order.fxRequired      = !sourceAmount.currencyCode()
                                             .equals(destination.walletId() != null
                                                     ? sourceAmount.currencyCode()
                                                     : sourceAmount.currencyCode());
        order.purposeCode     = purposeCode;
        order.description     = description;
        order.customerId      = customerId;
        order.status          = PaymentStatus.INITIATED;
        order.sanctionsCleared = false;
        order.amlCleared       = false;
        order.createdAt       = Instant.now();
        order.updatedAt       = Instant.now();
        return order;
    }

    // ─── State-machine transitions ────────────────────────────────────────────

    /** Moves the order to VALIDATING. Called as the first Saga step. */
    public void startValidation() {
        transition(PaymentStatus.VALIDATING);
    }

    /** Marks validation as complete. */
    public void completeValidation(boolean sanctionsCleared, boolean amlCleared) {
        this.sanctionsCleared = sanctionsCleared;
        this.amlCleared       = amlCleared;
        transition(PaymentStatus.VALIDATED);
    }

    /** Begins fund reservation. */
    public void startAuthorisation() {
        transition(PaymentStatus.AUTHORISING);
    }

    /**
     * Completes fund reservation and optionally locks an FX rate.
     *
     * @param fxQuote  locked FX quote (null if same-currency payment)
     * @param totalFee total fees to be deducted
     */
    public void completeAuthorisation(FxQuote fxQuote, Money totalFee) {
        this.fxQuote  = fxQuote;
        this.fxRequired = fxQuote != null;
        if (fxQuote != null) {
            this.destinationAmount = fxQuote.targetAmount();
        }
        this.totalFee = totalFee != null ? totalFee : Money.zero(sourceAmount.currencyCode());
        transition(PaymentStatus.AUTHORISED);
    }

    /** Moves to EXECUTING — Saga is sending to rail. */
    public void startExecution(String selectedRail) {
        this.selectedRail = Objects.requireNonNull(selectedRail, "selectedRail is required");
        this.executedAt   = Instant.now();
        transition(PaymentStatus.EXECUTING);
    }

    /** Marks the payment as SENT to the external rail. */
    public void markSent(String railReference) {
        this.railReference = railReference;
        transition(PaymentStatus.SENT);
    }

    /** Settlement confirmation received — begin final ledger commit. */
    public void startSettlement() {
        transition(PaymentStatus.SETTLING);
    }

    /** Ledger fully finalised — payment SETTLED. */
    public void completeSettlement() {
        this.settledAt = Instant.now();
        transition(PaymentStatus.SETTLED);
    }

    /** Records a failure with a human-readable reason. */
    public void fail(String reason) {
        this.failureReason = reason;
        this.status        = PaymentStatus.FAILED;
        this.updatedAt     = Instant.now();
    }

    /** Cancels the payment (only allowed from cancellable states). */
    public void cancel(String reason) {
        if (!status.isCancellable()) {
            throw new IllegalStateException(
                    "Cannot cancel payment in status: " + status);
        }
        this.failureReason = reason;
        this.status        = PaymentStatus.CANCELLED;
        this.updatedAt     = Instant.now();
    }

    /** Marks the payment as REVERSED (post-settlement chargeback). */
    public void reverse() {
        transition(PaymentStatus.REVERSED);
    }

    /** Attaches an FX quote (called when FX requirement is determined). */
    public void attachFxQuote(FxQuote quote) {
        this.fxQuote  = Objects.requireNonNull(quote);
        this.fxRequired = true;
        this.destinationAmount = quote.targetAmount();
    }

    /** Sets the risk score from the risk-scoring engine. */
    public void setRiskScore(BigDecimal riskScore) {
        this.riskScore = riskScore;
    }

    // ─── Private helpers ──────────────────────────────────────────────────────

    private void transition(PaymentStatus next) {
        status.assertCanTransitionTo(next);
        this.status    = next;
        this.updatedAt = Instant.now();
    }

    // ─── Getters (no setters — immutable invariants enforced by methods above) ─

    public UUID          getId()              { return id; }
    public String        getIdempotencyKey()  { return idempotencyKey; }
    public String        getClientReference() { return clientReference; }
    public PaymentStatus getStatus()          { return status; }
    public PaymentType   getPaymentType()     { return paymentType; }
    public int           getVersion()         { return version; }
    public PaymentParty  getSource()          { return source; }
    public PaymentParty  getDestination()     { return destination; }
    public Money         getSourceAmount()    { return sourceAmount; }
    public Money         getDestinationAmount(){ return destinationAmount; }
    public Money         getTotalFee()        { return totalFee; }
    public boolean       isFxRequired()       { return fxRequired; }
    public FxQuote       getFxQuote()         { return fxQuote; }
    public String        getSelectedRail()    { return selectedRail; }
    public String        getRailReference()   { return railReference; }
    public String        getPurposeCode()     { return purposeCode; }
    public String        getDescription()     { return description; }
    public String        getCustomerId()      { return customerId; }
    public BigDecimal    getRiskScore()       { return riskScore; }
    public boolean       isSanctionsCleared() { return sanctionsCleared; }
    public boolean       isAmlCleared()       { return amlCleared; }
    public Instant       getCreatedAt()       { return createdAt; }
    public Instant       getUpdatedAt()       { return updatedAt; }
    public Instant       getExecutedAt()      { return executedAt; }
    public Instant       getSettledAt()       { return settledAt; }
    public String        getFailureReason()   { return failureReason; }
    public UUID          getSagaId()          { return sagaId; }

    /**
     * Reconstructs a PaymentOrder from persisted state (used by the persistence mapper).
     * Does NOT enforce state-machine transitions — it simply restores state.
     */
    public static PaymentOrder reconstruct(
            UUID id, UUID sagaId, String idempotencyKey, String clientReference,
            PaymentStatus status, PaymentType paymentType, int version,
            PaymentParty source, PaymentParty destination,
            Money sourceAmount, Money destinationAmount, Money totalFee,
            boolean fxRequired, FxQuote fxQuote,
            String selectedRail, String railReference,
            String purposeCode, String description, String customerId,
            java.math.BigDecimal riskScore, boolean sanctionsCleared, boolean amlCleared,
            Instant createdAt, Instant updatedAt, Instant executedAt, Instant settledAt,
            String failureReason) {

        PaymentOrder o = new PaymentOrder();
        o.id                = id;
        o.sagaId            = sagaId;
        o.idempotencyKey    = idempotencyKey;
        o.clientReference   = clientReference;
        o.status            = status;
        o.paymentType       = paymentType;
        o.version           = version;
        o.source            = source;
        o.destination       = destination;
        o.sourceAmount      = sourceAmount;
        o.destinationAmount = destinationAmount;
        o.totalFee          = totalFee;
        o.fxRequired        = fxRequired;
        o.fxQuote           = fxQuote;
        o.selectedRail      = selectedRail;
        o.railReference     = railReference;
        o.purposeCode       = purposeCode;
        o.description       = description;
        o.customerId        = customerId;
        o.riskScore         = riskScore;
        o.sanctionsCleared  = sanctionsCleared;
        o.amlCleared        = amlCleared;
        o.createdAt         = createdAt;
        o.updatedAt         = updatedAt;
        o.executedAt        = executedAt;
        o.settledAt         = settledAt;
        o.failureReason     = failureReason;
        return o;
    }

    // JPA requires a no-arg constructor; kept package-private to discourage direct use
    protected PaymentOrder() {}
}
