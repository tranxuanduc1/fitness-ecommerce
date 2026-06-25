package com.duc.commerce_core_service.checkout.repository;

import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

public interface CheckoutSessionRepository extends JpaRepository<CheckoutSession, UUID> {

    Optional<CheckoutSession> findBySessionCode(String sessionCode);

    boolean existsBySessionCode(String sessionCode);

    Page<CheckoutSession> findByCartId(UUID cartId, Pageable pageable);

    Page<CheckoutSession> findByCustomerId(UUID customerId, Pageable pageable);

    Page<CheckoutSession> findByStatus(CheckoutSessionStatus status, Pageable pageable);

    Optional<CheckoutSession> findFirstByCartIdAndStatusInOrderByCreatedAtDesc(
            UUID cartId,
            Collection<CheckoutSessionStatus> statuses
    );

    @Query("""
            SELECT s
            FROM CheckoutSession s
            WHERE (:cartId IS NULL OR s.cart.id = :cartId)
              AND (:customerId IS NULL OR s.customer.id = :customerId)
              AND (:status IS NULL OR s.status = :status)
            """)
    Page<CheckoutSession> search(
            @Param("cartId") UUID cartId,
            @Param("customerId") UUID customerId,
            @Param("status") CheckoutSessionStatus status,
            Pageable pageable
    );
}
