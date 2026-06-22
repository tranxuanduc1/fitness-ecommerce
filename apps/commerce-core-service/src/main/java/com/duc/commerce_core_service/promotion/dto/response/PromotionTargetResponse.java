package com.duc.commerce_core_service.promotion.dto.response;

import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PromotionTargetResponse(
        UUID id,
        UUID promotionId,
        PromotionTargetScope targetScope,
        UUID targetId,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
