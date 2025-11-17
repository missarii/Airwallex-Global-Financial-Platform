package com.airwallex.payment.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for double-entry ledger entries.
 *
 * <p>Schema: ledger_entries — immutable once written (no updates allowed).
 */
@Entity
@Table(
    name = "ledger_entries",
    indexes = {
        @Index(name = "idx_le_payment_order_id", columnList = "payment_order_id"),
        @Index(name = "idx_le_wallet_id",         columnList = "wallet_id"),
        @Index(name = "idx_le_posted_at",         columnList = "posted_at")
    }
)
@EntityListeners(AuditingEntityListener.class)
public class LedgerEntryEntity {

    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "payment_order_id", nullable = false, columnDefinition = "uuid")
    private UUID paymentOrderId;

    @Column(name = "wallet_id",   nullable = false, length = 128)
    private String walletId;

    @Column(name = "entry_type",  nullable = false, length = 8)  // DEBIT, CREDIT
    private String entryType;

    @Column(name = "amount",      nullable = false, precision = 28, scale = 8)
    private BigDecimal amount;

    @Column(name = "currency",    nullable = false, length = 3)
    private String currency;

    @Column(name = "balance_before", nullable = false, precision = 28, scale = 8)
    private BigDecimal balanceBefore;

    @Column(name = "balance_after",  nullable = false, precision = 28, scale = 8)
    private BigDecimal balanceAfter;

    @Column(name = "description", length = 512)
    private String description;

    @CreatedDate
    @Column(name = "posted_at", nullable = false, updatable = false)
    private Instant postedAt;

    @Column(name = "value_date")
    private Instant valueDate;

    // ─── Getters & Setters ────────────────────────────────────────────────────

    public UUID       getId()              { return id; }
    public void       setId(UUID v)        { this.id = v; }
    public UUID       getPaymentOrderId()  { return paymentOrderId; }
    public void       setPaymentOrderId(UUID v){ this.paymentOrderId = v; }
    public String     getWalletId()        { return walletId; }
    public void       setWalletId(String v){ this.walletId = v; }
    public String     getEntryType()       { return entryType; }
    public void       setEntryType(String v){ this.entryType = v; }
    public BigDecimal getAmount()          { return amount; }
    public void       setAmount(BigDecimal v){ this.amount = v; }
    public String     getCurrency()        { return currency; }
    public void       setCurrency(String v){ this.currency = v; }
    public BigDecimal getBalanceBefore()   { return balanceBefore; }
    public void       setBalanceBefore(BigDecimal v){ this.balanceBefore = v; }
    public BigDecimal getBalanceAfter()    { return balanceAfter; }
    public void       setBalanceAfter(BigDecimal v){ this.balanceAfter = v; }
    public String     getDescription()    { return description; }
    public void       setDescription(String v){ this.description = v; }
    public Instant    getPostedAt()        { return postedAt; }
    public Instant    getValueDate()       { return valueDate; }
    public void       setValueDate(Instant v){ this.valueDate = v; }
}
