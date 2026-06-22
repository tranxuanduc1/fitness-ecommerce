package com.duc.commerce_core_service.promotion.dto.request;

import java.util.UUID;

public record CouponUsageSearchRequest(
        UUID couponId,
        UUID customerId,
        UUID cartId,
        UUID checkoutSessionId,
        Integer page,
        Integer pageSize
) {
}
