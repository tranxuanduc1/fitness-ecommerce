package com.duc.commerce_core_service.promotion.dto.request;

import com.duc.commerce_core_service.promotion.enums.PromotionStatus;

public record PromotionSearchRequest(
        String keyword,
        PromotionStatus status,
        Integer page,
        Integer pageSize
) {
}
