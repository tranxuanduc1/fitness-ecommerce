package com.duc.commerce_core_service.product.dto.response;

import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record PriceSummaryResponse(
        CurrencyCode currency,
        BigDecimal basePrice,
        BigDecimal salePrice,
        BigDecimal currentPrice,
        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        PriceSource source
) {
}
