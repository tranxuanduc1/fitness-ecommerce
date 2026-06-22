package com.duc.commerce_core_service.promotion.repository;

import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CouponRepository extends JpaRepository<Coupon, UUID> {

    Optional<Coupon> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Coupon> findByCouponCodeAndDeletedAtIsNull(String couponCode);

    boolean existsByCouponCodeAndDeletedAtIsNull(String couponCode);

    Page<Coupon> findByDeletedAtIsNull(Pageable pageable);

    List<Coupon> findByPromotionIdAndDeletedAtIsNull(UUID promotionId);

    Page<Coupon> findByPromotionIdAndDeletedAtIsNull(UUID promotionId, Pageable pageable);

    Page<Coupon> findByStatusAndDeletedAtIsNull(CouponStatus status, Pageable pageable);

    @Query("""
            SELECT c
            FROM Coupon c
            WHERE c.deletedAt IS NULL
              AND (:promotionId IS NULL OR c.promotion.id = :promotionId)
              AND (:status IS NULL OR c.status = :status)
            """)
    Page<Coupon> search(
            @Param("promotionId") UUID promotionId,
            @Param("status") CouponStatus status,
            Pageable pageable
    );
}
