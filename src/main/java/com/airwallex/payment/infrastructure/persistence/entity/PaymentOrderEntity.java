package com.airwallex.payment.infrastructure.persistence.entity;

import com.airwallex.payment.domain.model.PaymentStatus;
import com.airwallex.payment.domain.model.PaymentType;
import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for the {@code payment_orders} table.
 *
 * <p>Intentionally separate from the domain aggregate ({@link com.airwallex.payment.domain.model.PaymentOrder})
 * to maintain a clean anti-corruption boundary between the persistence
 * model and the domain model.
 *
 * <p>Uses {@code @Version} for JPA optimistic locking, preventing concurrent
 * updates from silently overwriting each other on high-concurrency ledger paths.
 */
@Entity
@Table(
    name = "payment_orders",
    indexes = {
        @Index(name = "idx_po_idempotency_key", columnList = "idempotency_key", unique = true),
        @Index(name = "idx_po_customer_id",     columnList = "customer_id"),
        @Index(name = "idx_po_status",           columnList = "status"),
        @Index(name = "idx_po_saga_id",          columnList = "saga_id"),
        @Index(name = "idx_po_created_at",       columnList = "created_at")
    }
)
@EntityListeners(AuditingEntityListener.class)
public class PaymentOrderEntity {

    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Version
    @Column(nullable = false)
    private int version;

    // ─── Idempotency & references ─────────────────────────────────────────────

    @Column(name = "idempotency_key", nullable = false, length = 255, unique = true)
    private String idempotencyKey;

    @Column(name = "client_reference", nullable = false, length = 255)
    private String clientReference;

    @Column(name = "request_hash", length = 64)
    private String requestHash;

    // ─── Lifecycle ────────────────────────────────────────────────────────────

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", nullable = false, length = 32)
    private PaymentType paymentType;

    // ─── Source party ─────────────────────────────────────────────────────────

    @Column(name = "source_party_id",     length = 128)
    private String sourcePartyId;

    @Column(name = "source_display_name", length = 255)
    private String sourceDisplayName;

    @Column(name = "source_wallet_id",    length = 128)
    private String sourceWalletId;

    @Column(name = "source_country_code", length = 3)
    private String sourceCountryCode;

    // ─── Destination party ────────────────────────────────────────────────────

    @Column(name = "dest_party_id",       length = 128)
    private String destPartyId;

    @Column(name = "dest_display_name",   length = 255)
    private String destDisplayName;

    @Column(name = "dest_wallet_id",      length = 128)
    private String destWalletId;

    @Column(name = "dest_account_token",  length = 512)
    private String destAccountToken;   // tokenised — NOT raw account number

    @Column(name = "dest_bank_code",      length = 32)
    private String destBankCode;

    @Column(name = "dest_country_code",   length = 3)
    private String destCountryCode;

    @Column(name = "dest_account_type",   length = 16)
    private String destAccountType;

    // ─── Amounts ──────────────────────────────────────────────────────────────

    @Column(name = "source_amount",      nullable = false, precision = 28, scale = 8)
    private BigDecimal sourceAmount;

    @Column(name = "source_currency",    nullable = false, length = 3)
    private String sourceCurrency;

    @Column(name = "dest_amount",        precision = 28, scale = 8)
    private BigDecimal destAmount;

    @Column(name = "dest_currency",      length = 3)
    private String destCurrency;

    @Column(name = "total_fee",          precision = 28, scale = 8)
    private BigDecimal totalFee;

    @Column(name = "fee_currency",       length = 3)
    private String feeCurrency;

    // ─── FX ───────────────────────────────────────────────────────────────────

    @Column(name = "fx_required")
    private boolean fxRequired;

    @Column(name = "fx_quote_id", columnDefinition = "uuid")
    private UUID fxQuoteId;

    @Column(name = "fx_client_rate", precision = 28, scale = 10)
    private BigDecimal fxClientRate;

    @Column(name = "fx_interbank_rate", precision = 28, scale = 10)
    private BigDecimal fxInterbankRate;

    @Column(name = "fx_margin_percent", precision = 10, scale = 6)
    private BigDecimal fxMarginPercent;

    @Column(name = "fx_locked_at")
    private Instant fxLockedAt;

    @Column(name = "fx_expires_at")
    private Instant fxExpiresAt;

    // ─── Rail ─────────────────────────────────────────────────────────────────

    @Column(name = "selected_rail", length = 64)
    private String selectedRail;

    @Column(name = "rail_reference", length = 128)
    private String railReference;

    // ─── Purpose & metadata ───────────────────────────────────────────────────

    @Column(name = "purpose_code",  length = 10)
    private String purposeCode;

    @Column(name = "description",   length = 512)
    private String description;

    @Column(name = "customer_id",   nullable = false, length = 128)
    private String customerId;

    // ─── Risk & compliance ────────────────────────────────────────────────────

    @Column(name = "risk_score", precision = 6, scale = 4)
    private BigDecimal riskScore;

    @Column(name = "sanctions_cleared")
    private boolean sanctionsCleared;

    @Column(name = "aml_cleared")
    private boolean amlCleared;

    // ─── Failure / cancellation ───────────────────────────────────────────────

    @Column(name = "failure_reason", length = 1024)
    private String failureReason;

    // ─── Saga ─────────────────────────────────────────────────────────────────

    @Column(name = "saga_id", columnDefinition = "uuid")
    private UUID sagaId;

    // ─── Timestamps ───────────────────────────────────────────────────────────

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "executed_at")
    private Instant executedAt;

    @Column(name = "settled_at")
    private Instant settledAt;

    // ─── Getters & Setters ────────────────────────────────────────────────────

    public UUID          getId()               { return id; }
    public void          setId(UUID id)        { this.id = id; }
    public int           getVersion()          { return version; }
    public String        getIdempotencyKey()   { return idempotencyKey; }
    public void          setIdempotencyKey(String k) { this.idempotencyKey = k; }
    public String        getClientReference()  { return clientReference; }
    public void          setClientReference(String r){ this.clientReference = r; }
    public String        getRequestHash()      { return requestHash; }
    public void          setRequestHash(String h)    { this.requestHash = h; }
    public PaymentStatus getStatus()           { return status; }
    public void          setStatus(PaymentStatus s)  { this.status = s; }
    public PaymentType   getPaymentType()      { return paymentType; }
    public void          setPaymentType(PaymentType t){ this.paymentType = t; }
    public String        getSourcePartyId()    { return sourcePartyId; }
    public void          setSourcePartyId(String v)  { this.sourcePartyId = v; }
    public String        getSourceDisplayName(){ return sourceDisplayName; }
    public void          setSourceDisplayName(String v){ this.sourceDisplayName = v; }
    public String        getSourceWalletId()   { return sourceWalletId; }
    public void          setSourceWalletId(String v) { this.sourceWalletId = v; }
    public String        getSourceCountryCode(){ return sourceCountryCode; }
    public void          setSourceCountryCode(String v){ this.sourceCountryCode = v; }
    public String        getDestPartyId()      { return destPartyId; }
    public void          setDestPartyId(String v)    { this.destPartyId = v; }
    public String        getDestDisplayName()  { return destDisplayName; }
    public void          setDestDisplayName(String v){ this.destDisplayName = v; }
    public String        getDestWalletId()     { return destWalletId; }
    public void          setDestWalletId(String v)   { this.destWalletId = v; }
    public String        getDestAccountToken() { return destAccountToken; }
    public void          setDestAccountToken(String v){ this.destAccountToken = v; }
    public String        getDestBankCode()     { return destBankCode; }
    public void          setDestBankCode(String v)   { this.destBankCode = v; }
    public String        getDestCountryCode()  { return destCountryCode; }
    public void          setDestCountryCode(String v){ this.destCountryCode = v; }
    public String        getDestAccountType()  { return destAccountType; }
    public void          setDestAccountType(String v){ this.destAccountType = v; }
    public BigDecimal    getSourceAmount()     { return sourceAmount; }
    public void          setSourceAmount(BigDecimal v){ this.sourceAmount = v; }
    public String        getSourceCurrency()   { return sourceCurrency; }
    public void          setSourceCurrency(String v) { this.sourceCurrency = v; }
    public BigDecimal    getDestAmount()       { return destAmount; }
    public void          setDestAmount(BigDecimal v) { this.destAmount = v; }
    public String        getDestCurrency()     { return destCurrency; }
    public void          setDestCurrency(String v)   { this.destCurrency = v; }
    public BigDecimal    getTotalFee()         { return totalFee; }
    public void          setTotalFee(BigDecimal v)   { this.totalFee = v; }
    public String        getFeeCurrency()      { return feeCurrency; }
    public void          setFeeCurrency(String v)    { this.feeCurrency = v; }
    public boolean       isFxRequired()        { return fxRequired; }
    public void          setFxRequired(boolean v)    { this.fxRequired = v; }
    public UUID          getFxQuoteId()        { return fxQuoteId; }
    public void          setFxQuoteId(UUID v)  { this.fxQuoteId = v; }
    public BigDecimal    getFxClientRate()     { return fxClientRate; }
    public void          setFxClientRate(BigDecimal v){ this.fxClientRate = v; }
    public BigDecimal    getFxInterbankRate()  { return fxInterbankRate; }
    public void          setFxInterbankRate(BigDecimal v){ this.fxInterbankRate = v; }
    public BigDecimal    getFxMarginPercent()  { return fxMarginPercent; }
    public void          setFxMarginPercent(BigDecimal v){ this.fxMarginPercent = v; }
    public Instant       getFxLockedAt()       { return fxLockedAt; }
    public void          setFxLockedAt(Instant v)    { this.fxLockedAt = v; }
    public Instant       getFxExpiresAt()      { return fxExpiresAt; }
    public void          setFxExpiresAt(Instant v)   { this.fxExpiresAt = v; }
    public String        getSelectedRail()     { return selectedRail; }
    public void          setSelectedRail(String v)   { this.selectedRail = v; }
    public String        getRailReference()    { return railReference; }
    public void          setRailReference(String v)  { this.railReference = v; }
    public String        getPurposeCode()      { return purposeCode; }
    public void          setPurposeCode(String v)    { this.purposeCode = v; }
    public String        getDescription()      { return description; }
    public void          setDescription(String v)    { this.description = v; }
    public String        getCustomerId()       { return customerId; }
    public void          setCustomerId(String v)     { this.customerId = v; }
    public BigDecimal    getRiskScore()        { return riskScore; }
    public void          setRiskScore(BigDecimal v)  { this.riskScore = v; }
    public boolean       isSanctionsCleared() { return sanctionsCleared; }
    public void          setSanctionsCleared(boolean v){ this.sanctionsCleared = v; }
    public boolean       isAmlCleared()       { return amlCleared; }
    public void          setAmlCleared(boolean v)    { this.amlCleared = v; }
    public String        getFailureReason()    { return failureReason; }
    public void          setFailureReason(String v)  { this.failureReason = v; }
    public UUID          getSagaId()           { return sagaId; }
    public void          setSagaId(UUID v)     { this.sagaId = v; }
    public Instant       getCreatedAt()        { return createdAt; }
    public Instant       getUpdatedAt()        { return updatedAt; }
    public Instant       getExecutedAt()       { return executedAt; }
    public void          setExecutedAt(Instant v)    { this.executedAt = v; }
    public Instant       getSettledAt()        { return settledAt; }
    public void          setSettledAt(Instant v)     { this.settledAt = v; }
}
