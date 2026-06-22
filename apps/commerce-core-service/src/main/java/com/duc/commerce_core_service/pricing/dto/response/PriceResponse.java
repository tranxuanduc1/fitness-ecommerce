package com.duc.commerce_core_service.pricing.dto.response;

import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PriceResponse(
        UUID id,
        UUID skuId,
        CurrencyCode currency,
        BigDecimal basePrice,
        BigDecimal salePrice,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        PriceSource source,
        PriceStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
