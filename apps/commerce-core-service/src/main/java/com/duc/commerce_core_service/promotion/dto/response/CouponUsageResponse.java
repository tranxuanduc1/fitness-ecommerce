package com.duc.commerce_core_service.promotion.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CouponUsageResponse(
        UUID id,
        UUID couponId,
        UUID customerId,
        UUID cartId,
        UUID checkoutSessionId,
        BigDecimal usedAmount,
        OffsetDateTime usedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
