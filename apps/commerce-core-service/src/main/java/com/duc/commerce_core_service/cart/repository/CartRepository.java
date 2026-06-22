package com.duc.commerce_core_service.cart.repository;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CartRepository extends JpaRepository<Cart, UUID> {

    Optional<Cart> findByCustomerId(UUID customerId);

    Optional<Cart> findByCustomerIdAndStatus(UUID customerId, CartStatus status);

    Optional<Cart> findByGuestToken(String guestToken);

    Optional<Cart> findByGuestTokenAndStatus(String guestToken, CartStatus status);

    Page<Cart> findByStatus(CartStatus status, Pageable pageable);
}
