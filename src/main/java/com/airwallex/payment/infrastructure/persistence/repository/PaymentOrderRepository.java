package com.airwallex.payment.infrastructure.persistence.repository;

import com.airwallex.payment.domain.model.PaymentStatus;
import com.airwallex.payment.infrastructure.persistence.entity.PaymentOrderEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
 * JPA repository for {@link PaymentOrderEntity}.
 *
 * <p>Provides CRUD, pagination, and specialised query methods for the
 * payment_orders table. Optimistic locking is handled via the {@code @Version}
 * field on the entity; pessimistic locking is available for select use-cases
 * via the {@code @Lock} annotated methods.
 */
@Repository
public interface PaymentOrderRepository extends JpaRepository<PaymentOrderEntity, UUID> {

    /**
     * Finds a payment by the client-supplied idempotency key.
     * Idempotency keys are globally unique per customer per business day.
     */
    Optional<PaymentOrderEntity> findByIdempotencyKey(String idempotencyKey);

    /**
     * Finds a payment by idempotency key with a pessimistic write lock.
     * Used during idempotency checking to prevent concurrent double-creation.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentOrderEntity p WHERE p.idempotencyKey = :key")
    Optional<PaymentOrderEntity> findByIdempotencyKeyForUpdate(@Param("key") String key);

    /**
     * Retrieves all payments for a given customer, newest first.
     */
    Page<PaymentOrderEntity> findByCustomerIdOrderByCreatedAtDesc(
            String customerId, Pageable pageable);

    /**
     * Finds payments in a specific status for operational processing.
     */
    List<PaymentOrderEntity> findByStatus(PaymentStatus status);

    /**
     * Finds payments in a given set of statuses for batch processing.
     */
    @Query("SELECT p FROM PaymentOrderEntity p WHERE p.status IN :statuses")
    List<PaymentOrderEntity> findByStatusIn(@Param("statuses") List<PaymentStatus> statuses);

    /**
     * Finds all payments associated with a Saga instance.
     */
    List<PaymentOrderEntity> findBySagaId(UUID sagaId);

    /**
     * Checks if an idempotency key already exists (fast existence check).
     */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Retrieves a payment for saga orchestration update with pessimistic lock.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PaymentOrderEntity p WHERE p.id = :id")
    Optional<PaymentOrderEntity> findByIdForUpdate(@Param("id") UUID id);
}
