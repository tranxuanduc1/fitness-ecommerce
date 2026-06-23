package com.duc.commerce_core_service.product.dto.response;

import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.SkuStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SkuResponse(
        UUID id,
        UUID productId,
        String skuCode,
        String barcode,
        String name,
        String color,
        String size,
        SkuStatus status,
        Boolean sellable,
        CurrencyCode currency,
        BigDecimal basePrice,
        BigDecimal salePrice,
        BigDecimal currentPrice,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        PriceSource source,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
