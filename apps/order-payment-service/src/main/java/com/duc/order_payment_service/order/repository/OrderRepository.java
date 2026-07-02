package com.duc.order_payment_service.order.repository;

import com.duc.order_payment_service.order.entity.Order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByOrderCode(String orderCode);
    Optional<Order> findByCheckoutSessionId(UUID checkoutSessionId);
    Page<Order> findByCustomerId(UUID customerId, Pageable pageable);
}
