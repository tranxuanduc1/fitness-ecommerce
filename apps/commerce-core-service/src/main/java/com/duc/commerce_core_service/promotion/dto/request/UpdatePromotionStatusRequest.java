package com.duc.commerce_core_service.promotion.dto.request;

import com.duc.commerce_core_service.promotion.enums.PromotionStatus;
import jakarta.validation.constraints.NotNull;

public record UpdatePromotionStatusRequest(
        @NotNull(message = "Status is required")
        PromotionStatus status
) {
}
