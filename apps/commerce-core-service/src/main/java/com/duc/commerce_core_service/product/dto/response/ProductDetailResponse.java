package com.duc.commerce_core_service.product.dto.response;

import com.duc.commerce_core_service.product.enums.ProductCommercialSource;
import com.duc.commerce_core_service.product.enums.ProductCommercialStatus;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ProductDetailResponse(
        UUID id,
        String productCode,
        String brand,
        UUID categoryId,
        ProductCommercialStatus status,
        ProductCommercialSource source,
        String externalProductId,
        PriceSummaryResponse currentPrice,
        List<SkuWithPriceResponse> skus,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
