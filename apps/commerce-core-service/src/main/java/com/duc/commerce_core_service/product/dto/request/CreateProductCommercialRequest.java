package com.duc.commerce_core_service.product.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateProductCommercialRequest(

        @NotBlank(message = "Product code is required")
        @Size(max = 100, message = "Product code must not exceed 100 characters")
        String productCode,

        @Size(max = 100, message = "Brand must not exceed 100 characters")
        String brand,

        UUID categoryId
) {
}