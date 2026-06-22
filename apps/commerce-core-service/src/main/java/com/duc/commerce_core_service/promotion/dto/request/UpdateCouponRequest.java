package com.duc.commerce_core_service.promotion.dto.request;

import jakarta.validation.constraints.Min;

import java.time.OffsetDateTime;
import java.util.UUID;

public record UpdateCouponRequest(
        UUID promotionId,

        @Min(value = 0, message = "Total quota must be zero or greater")
        Integer totalQuota,

        @Min(value = 0, message = "Per customer limit must be zero or greater")
        Integer perCustomerLimit,

        OffsetDateTime startsAt,
        OffsetDateTime endsAt
) {
}
