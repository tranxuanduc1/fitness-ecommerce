package com.duc.commerce_core_service.promotion.mapper;

import com.duc.commerce_core_service.promotion.dto.request.CreateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.request.UpdateCouponRequest;
import com.duc.commerce_core_service.promotion.dto.response.CouponResponse;
import com.duc.commerce_core_service.promotion.entity.Coupon;
import com.duc.commerce_core_service.promotion.entity.Promotion;
import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Component
public class CouponMapper {

    public Coupon toEntity(CreateCouponRequest request, Promotion promotion) {
        Coupon coupon = new Coupon();
        coupon.setPromotion(promotion);
        coupon.setCouponCode(request.couponCode());
        coupon.setStatus(CouponStatus.ACTIVE);
        apply(coupon, request.totalQuota(), request.perCustomerLimit(), request.startsAt(), request.endsAt());
        return coupon;
    }

    public void updateEntity(Coupon coupon, UpdateCouponRequest request, Promotion promotion) {
        coupon.setPromotion(promotion);
        apply(coupon, request.totalQuota(), request.perCustomerLimit(), request.startsAt(), request.endsAt());
    }

    public CouponResponse toResponse(Coupon coupon) {
        return new CouponResponse(
                coupon.getId(),
                coupon.getPromotion() == null ? null : coupon.getPromotion().getId(),
                coupon.getCouponCode(),
                coupon.getTotalQuota(),
                coupon.getUsedCount(),
                coupon.getPerCustomerLimit(),
                coupon.getStartsAt(),
                coupon.getEndsAt(),
                coupon.getStatus(),
                coupon.getCreatedAt(),
                coupon.getUpdatedAt()
        );
    }

    private void apply(Coupon coupon, Integer totalQuota, Integer perCustomerLimit,
                       OffsetDateTime startsAt, OffsetDateTime endsAt) {
        coupon.setTotalQuota(totalQuota);
        coupon.setPerCustomerLimit(perCustomerLimit);
        coupon.setStartsAt(startsAt == null ? OffsetDateTime.now() : startsAt);
        coupon.setEndsAt(endsAt);
    }
}
