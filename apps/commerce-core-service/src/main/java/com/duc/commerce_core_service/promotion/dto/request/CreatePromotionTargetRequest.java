package com.duc.commerce_core_service.promotion.dto.request;

import com.duc.commerce_core_service.promotion.enums.PromotionTargetScope;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreatePromotionTargetRequest(
        @NotNull(message = "Promotion id is required")
        UUID promotionId,

        @NotNull(message = "Target scope is required")
        PromotionTargetScope targetScope,

        UUID targetId
) {
}
