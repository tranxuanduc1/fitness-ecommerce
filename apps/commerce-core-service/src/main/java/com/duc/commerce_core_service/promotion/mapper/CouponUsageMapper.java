package com.duc.commerce_core_service.promotion.mapper;

import com.duc.commerce_core_service.promotion.dto.response.CouponUsageResponse;
import com.duc.commerce_core_service.promotion.entity.CouponUsage;
import org.springframework.stereotype.Component;

@Component
public class CouponUsageMapper {

    public CouponUsageResponse toResponse(CouponUsage usage) {
        return new CouponUsageResponse(
                usage.getId(),
                usage.getCoupon().getId(),
                usage.getCustomerId(),
                usage.getCartId(),
                usage.getCheckoutSessionId(),
                usage.getUsedAmount(),
                usage.getUsedAt(),
                usage.getCreatedAt(),
                usage.getUpdatedAt()
        );
    }
}
