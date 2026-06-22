package com.duc.commerce_core_service.promotion.repository;

import com.duc.commerce_core_service.promotion.entity.CouponUsage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CouponUsageRepository extends JpaRepository<CouponUsage, UUID> {

    List<CouponUsage> findByCouponId(UUID couponId);

    Page<CouponUsage> findByCouponId(UUID couponId, Pageable pageable);

    Page<CouponUsage> findByCustomerId(UUID customerId, Pageable pageable);

    Page<CouponUsage> findByCartId(UUID cartId, Pageable pageable);

    Page<CouponUsage> findByCheckoutSessionId(UUID checkoutSessionId, Pageable pageable);

    long countByCouponIdAndCustomerId(UUID couponId, UUID customerId);
}
