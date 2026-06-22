package com.duc.commerce_core_service.checkout.repository;

import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CheckoutSessionRepository extends JpaRepository<CheckoutSession, UUID> {

    Optional<CheckoutSession> findBySessionCode(String sessionCode);

    boolean existsBySessionCode(String sessionCode);

    Page<CheckoutSession> findByCartId(UUID cartId, Pageable pageable);

    Page<CheckoutSession> findByCustomerId(UUID customerId, Pageable pageable);

    Page<CheckoutSession> findByStatus(CheckoutSessionStatus status, Pageable pageable);
}
