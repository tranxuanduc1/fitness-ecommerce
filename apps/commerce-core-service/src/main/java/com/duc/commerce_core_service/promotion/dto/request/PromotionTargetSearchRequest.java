package com.duc.commerce_core_service.promotion.dto.request;

import java.util.UUID;

public record PromotionTargetSearchRequest(
        UUID promotionId,
        Integer page,
        Integer pageSize
) {
}
