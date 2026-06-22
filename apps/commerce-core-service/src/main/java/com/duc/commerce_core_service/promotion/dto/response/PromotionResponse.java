package com.duc.commerce_core_service.promotion.dto.response;

import com.duc.commerce_core_service.promotion.enums.DiscountType;
import com.duc.commerce_core_service.promotion.enums.PromotionStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PromotionResponse(
        UUID id,
        String promotionCode,
        String name,
        String description,
        DiscountType discountType,
        BigDecimal discountValue,
        BigDecimal maxDiscountAmount,
        BigDecimal minOrderAmount,
        OffsetDateTime startsAt,
        OffsetDateTime endsAt,
        PromotionStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
