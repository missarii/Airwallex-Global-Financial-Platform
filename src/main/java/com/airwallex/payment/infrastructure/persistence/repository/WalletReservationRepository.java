package com.airwallex.payment.infrastructure.persistence.repository;

import com.airwallex.payment.infrastructure.persistence.entity.WalletReservationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA repository for wallet reservations.
 */
@Repository
public interface WalletReservationRepository extends JpaRepository<WalletReservationEntity, UUID> {

    /**
     * Finds active reservations for a wallet to calculate reserved balance.
     */
    @Query("SELECT r FROM WalletReservationEntity r WHERE r.walletId = :walletId AND r.status = 'ACTIVE'")
    List<WalletReservationEntity> findActiveReservationsByWalletId(@Param("walletId") String walletId);

    /**
     * Finds a reservation for a payment order with a write lock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM WalletReservationEntity r WHERE r.paymentOrderId = :paymentOrderId AND r.status = 'ACTIVE'")
    Optional<WalletReservationEntity> findActiveReservationForPayment(@Param("paymentOrderId") UUID paymentOrderId);

    Optional<WalletReservationEntity> findByPaymentOrderId(UUID paymentOrderId);
}
