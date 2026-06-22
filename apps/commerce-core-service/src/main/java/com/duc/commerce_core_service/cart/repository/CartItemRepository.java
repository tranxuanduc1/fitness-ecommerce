package com.duc.commerce_core_service.cart.repository;

import com.duc.commerce_core_service.cart.entity.CartItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CartItemRepository extends JpaRepository<CartItem, UUID> {

    List<CartItem> findByCartId(UUID cartId);

    Optional<CartItem> findByCartIdAndSkuId(UUID cartId, UUID skuId);

    boolean existsByCartIdAndSkuId(UUID cartId, UUID skuId);

    void deleteByCartId(UUID cartId);
}
