package com.duc.commerce_core_service.product.dto.request;

import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;

import java.util.UUID;

public record ProductCommercialSearchRequest(
        String keyword,
        String brand,
        UUID categoryId,
        ProductCommercialStatus status,
        Integer page,
        Integer pageSize
) {
}
