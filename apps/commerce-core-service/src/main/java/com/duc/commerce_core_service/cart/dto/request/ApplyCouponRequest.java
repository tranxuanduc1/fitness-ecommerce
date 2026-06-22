package com.duc.commerce_core_service.cart.dto.request;

import jakarta.validation.constraints.NotBlank;

public record ApplyCouponRequest(
        @NotBlank(message = "Coupon code is required")
        String couponCode
) {
}
