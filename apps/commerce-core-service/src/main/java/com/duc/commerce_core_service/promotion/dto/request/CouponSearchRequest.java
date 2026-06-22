package com.duc.commerce_core_service.promotion.dto.request;

import com.duc.commerce_core_service.promotion.enums.CouponStatus;

import java.util.UUID;

public record CouponSearchRequest(
        UUID promotionId,
        CouponStatus status,
        Integer page,
        Integer pageSize
) {
}
