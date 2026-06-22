package com.duc.commerce_core_service.pricing.dto.request;

import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record UpdatePriceRequest(
        @NotNull(message = "SKU id is required")
        UUID skuId,
        CurrencyCode currency,

        @NotNull(message = "Base price is required")
        @Positive(message = "Base price must be greater than zero")
        BigDecimal basePrice,

        @PositiveOrZero(message = "Sale price must be zero or greater")
        BigDecimal salePrice,

        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        PriceSource source,
        PriceStatus status
) {
}
