package com.duc.commerce_core_service.promotion.dto.request;

import com.duc.commerce_core_service.promotion.enums.CouponStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateCouponStatusRequest(
        @NotNull(message = "Status is required")
        CouponStatus status
) {
}
