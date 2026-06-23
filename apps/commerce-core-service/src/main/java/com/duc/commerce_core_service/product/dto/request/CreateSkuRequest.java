package com.duc.commerce_core_service.product.dto.request;

import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateSkuRequest(
        @NotNull(message = "Product id is required")
        UUID productId,

        @NotBlank(message = "SKU code is required")
        @Size(max = 100, message = "SKU code must not exceed 100 characters")
        String skuCode,

        String barcode,

        @NotBlank(message = "Name is required")
        String name,

        String color,
        String size,
        Boolean sellable,

        CurrencyCode currency,

        @NotNull(message = "Base price is required")
        @Positive(message = "Base price must be greater than zero")
        BigDecimal basePrice,

        @PositiveOrZero(message = "Sale price must be zero or greater")
        BigDecimal salePrice,

        OffsetDateTime effectiveFrom,
        OffsetDateTime effectiveTo,
        PriceSource source
) {
}
