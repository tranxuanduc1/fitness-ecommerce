package com.duc.commerce_core_service.product.dto.request;

import jakarta.validation.constraints.NotBlank;

public record UpdateSkuRequest(
        String barcode,

        @NotBlank(message = "Name is required")
        String name,

        String color,
        String size,
        Boolean sellable
) {
}
