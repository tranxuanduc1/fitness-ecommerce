package com.duc.commerce_core_service.promotion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.util.UUID;

public record RecordCouponUsageRequest(
        @NotBlank(message = "Coupon code is required")
        String couponCode,

        UUID customerId,
        UUID cartId,
        UUID checkoutSessionId,

        @PositiveOrZero(message = "Used amount must be zero or greater")
        BigDecimal usedAmount
) {
}
