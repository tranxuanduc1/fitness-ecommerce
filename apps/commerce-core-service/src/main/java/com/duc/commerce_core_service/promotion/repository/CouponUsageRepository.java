package com.duc.commerce_core_service.promotion.repository;

import com.duc.commerce_core_service.promotion.entity.CouponUsage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CouponUsageRepository extends JpaRepository<CouponUsage, UUID> {

    List<CouponUsage> findByCouponId(UUID couponId);

    Page<CouponUsage> findByCouponId(UUID couponId, Pageable pageable);

    Page<CouponUsage> findByCustomerId(UUID customerId, Pageable pageable);

    Page<CouponUsage> findByCartId(UUID cartId, Pageable pageable);

    Page<CouponUsage> findByCheckoutSessionId(UUID checkoutSessionId, Pageable pageable);

    long countByCouponIdAndCustomerId(UUID couponId, UUID customerId);

    @Query("""
            SELECT u
            FROM CouponUsage u
            WHERE (:couponId IS NULL OR u.coupon.id = :couponId)
              AND (:customerId IS NULL OR u.customerId = :customerId)
              AND (:cartId IS NULL OR u.cartId = :cartId)
              AND (:checkoutSessionId IS NULL OR u.checkoutSessionId = :checkoutSessionId)
            """)
    Page<CouponUsage> search(
            @Param("couponId") UUID couponId,
            @Param("customerId") UUID customerId,
            @Param("cartId") UUID cartId,
            @Param("checkoutSessionId") UUID checkoutSessionId,
            Pageable pageable
    );
}
