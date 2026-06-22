package com.duc.commerce_core_service.promotion.dto.response;

import com.duc.commerce_core_service.promotion.enums.CouponStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CouponResponse(
        UUID id,
        UUID promotionId,
        String couponCode,
        Integer totalQuota,
        Integer usedCount,
        Integer perCustomerLimit,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        CouponStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
