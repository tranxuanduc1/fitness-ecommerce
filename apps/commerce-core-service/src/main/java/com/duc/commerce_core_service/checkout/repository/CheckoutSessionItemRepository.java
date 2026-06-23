package com.duc.commerce_core_service.checkout.repository;

import com.duc.commerce_core_service.checkout.entity.CheckoutSessionItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CheckoutSessionItemRepository extends JpaRepository<CheckoutSessionItem, UUID> {

    List<CheckoutSessionItem> findByCheckoutSessionId(UUID checkoutSessionId);

    void deleteByCheckoutSessionId(UUID checkoutSessionId);
}
