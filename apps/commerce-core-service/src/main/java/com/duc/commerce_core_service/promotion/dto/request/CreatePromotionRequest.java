package com.duc.commerce_core_service.promotion.dto.request;

import com.duc.commerce_core_service.promotion.enums.DiscountType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record CreatePromotionRequest(
        @NotBlank(message = "Promotion code is required")
        String promotionCode,

        @NotBlank(message = "Name is required")
        String name,

        String description,

        @NotNull(message = "Discount type is required")
        DiscountType discountType,

        @NotNull(message = "Discount value is required")
        @Positive(message = "Discount value must be greater than zero")
        BigDecimal discountValue,

        @PositiveOrZero(message = "Max discount amount must be zero or greater")
        BigDecimal maxDiscountAmount,

        @PositiveOrZero(message = "Min order amount must be zero or greater")
        BigDecimal minOrderAmount,

        OffsetDateTime startsAt,
        OffsetDateTime endsAt
) {
}
