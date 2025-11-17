package com.airwallex.payment.infrastructure.persistence.entity;

import jakarta.persistence.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for wallet balance reservations (authorization holds).
 *
 * <p>Schema: wallet_reservations
 */
@Entity
@Table(
    name = "wallet_reservations",
    indexes = {
        @Index(name = "idx_wr_wallet_id",       columnList = "wallet_id"),
        @Index(name = "idx_wr_payment_order_id", columnList = "payment_order_id"),
        @Index(name = "idx_wr_status",           columnList = "status")
    }
)
@EntityListeners(AuditingEntityListener.class)
public class WalletReservationEntity {

    @Id
    @Column(columnDefinition = "uuid", updatable = false, nullable = false)
    private UUID id;

    @Version
    private int version;

    @Column(name = "wallet_id",       nullable = false, length = 128)
    private String walletId;

    @Column(name = "payment_order_id", nullable = false, columnDefinition = "uuid")
    private UUID paymentOrderId;

    @Column(name = "amount",          nullable = false, precision = 28, scale = 8)
    private BigDecimal amount;

    @Column(name = "currency",        nullable = false, length = 3)
    private String currency;

    @Column(name = "status",          nullable = false, length = 16)
    private String status;  // ACTIVE, RELEASED, SETTLED, EXPIRED

    @CreatedDate
    @Column(name = "created_at",      nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "released_at")
    private Instant releasedAt;

    @Column(name = "expires_at",      nullable = false)
    private Instant expiresAt;

    // ─── Getters & Setters ────────────────────────────────────────────────────

    public UUID       getId()            { return id; }
    public void       setId(UUID v)      { this.id = v; }
    public int        getVersion()       { return version; }
    public String     getWalletId()      { return walletId; }
    public void       setWalletId(String v){ this.walletId = v; }
    public UUID       getPaymentOrderId(){ return paymentOrderId; }
    public void       setPaymentOrderId(UUID v){ this.paymentOrderId = v; }
    public BigDecimal getAmount()        { return amount; }
    public void       setAmount(BigDecimal v){ this.amount = v; }
    public String     getCurrency()      { return currency; }
    public void       setCurrency(String v){ this.currency = v; }
    public String     getStatus()        { return status; }
    public void       setStatus(String v){ this.status = v; }
    public Instant    getCreatedAt()     { return createdAt; }
    public Instant    getReleasedAt()    { return releasedAt; }
    public void       setReleasedAt(Instant v){ this.releasedAt = v; }
    public Instant    getExpiresAt()     { return expiresAt; }
    public void       setExpiresAt(Instant v){ this.expiresAt = v; }
}
