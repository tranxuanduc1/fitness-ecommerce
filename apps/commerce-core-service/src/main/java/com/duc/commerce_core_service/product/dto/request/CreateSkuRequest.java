package com.duc.commerce_core_service.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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
        Boolean sellable
) {
}
