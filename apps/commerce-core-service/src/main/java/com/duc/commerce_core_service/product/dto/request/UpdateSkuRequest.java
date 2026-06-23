package com.duc.commerce_core_service.product.dto.request;

import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record UpdateSkuRequest(
        String barcode,

        @NotBlank(message = "Name is required")
        String name,

        String color,
        String size,
        Boolean sellable,
        CurrencyCode currency,

        @Positive(message = "Base price must be greater than zero")
        BigDecimal basePrice,

        @PositiveOrZero(message = "Sale price must be zero or greater")
        BigDecimal salePrice,

        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        PriceSource source
) {
}
