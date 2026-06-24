package com.duc.commerce_core_service.integration.dto;

import com.duc.commerce_core_service.product.enums.CurrencyCode;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record SyncPriceFromD365Request(
        String skuCode,
        CurrencyCode currency,
        BigDecimal basePrice,
        BigDecimal salePrice,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        OffsetDateTime syncedAt
) {
}
