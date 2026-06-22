package com.duc.commerce_core_service.product.dto.request;

import com.duc.commerce_core_service.product.enums.SkuStatus;

import java.util.UUID;

public record SkuSearchRequest(
        UUID productId,
        String keyword,
        SkuStatus status,
        Integer page,
        Integer pageSize
) {
}
