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

    public int getPageOrDefault() {
        if (page == null || page < 1) {
            return 1;
        }

        return page;
    }

    public int getPageSizeOrDefault() {
        if (pageSize == null || pageSize < 1) {
            return 20;
        }

        return Math.min(pageSize, 100);
    }
}