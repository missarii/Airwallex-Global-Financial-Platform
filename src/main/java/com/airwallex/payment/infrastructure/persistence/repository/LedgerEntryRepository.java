package com.airwallex.payment.infrastructure.persistence.repository;

import com.airwallex.payment.infrastructure.persistence.entity.LedgerEntryEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

/**
 * JPA repository for immutable double-entry ledger records.
 */
@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntryEntity, UUID> {

    List<LedgerEntryEntity> findByPaymentOrderIdOrderByPostedAtAsc(UUID paymentOrderId);

    List<LedgerEntryEntity> findByWalletIdOrderByPostedAtDesc(String walletId);

    /**
     * Sums all CREDIT entries for a wallet to compute total credited amount.
     */
    @Query("""
            SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntryEntity l
            WHERE l.walletId = :walletId AND l.currency = :currency AND l.entryType = 'CREDIT'
            """)
    java.math.BigDecimal sumCredits(@Param("walletId") String walletId,
                                    @Param("currency") String currency);

    /**
     * Sums all DEBIT entries for a wallet to compute total debited amount.
     */
    @Query("""
            SELECT COALESCE(SUM(l.amount), 0) FROM LedgerEntryEntity l
            WHERE l.walletId = :walletId AND l.currency = :currency AND l.entryType = 'DEBIT'
            """)
    java.math.BigDecimal sumDebits(@Param("walletId") String walletId,
                                   @Param("currency") String currency);
}
