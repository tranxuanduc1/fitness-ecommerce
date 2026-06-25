package com.duc.commerce_core_service.cart.repository;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository extends JpaRepository<Cart, UUID> {

    Optional<Cart> findByCustomerId(UUID customerId);

    Optional<Cart> findByCustomerIdAndStatus(UUID customerId, CartStatus status);

    Optional<Cart> findByGuestToken(String guestToken);

    Optional<Cart> findByGuestTokenAndStatus(String guestToken, CartStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Cart c WHERE c.id = :id")
    Optional<Cart> findByIdForUpdate(@Param("id") UUID id);

    Page<Cart> findByStatus(CartStatus status, Pageable pageable);
}
