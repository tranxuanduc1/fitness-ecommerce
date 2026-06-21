package com.duc.commerce_core_service.product.dto.request;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record UpdateProductCommercialRequest(

        @Size(max = 100, message = "Brand must not exceed 100 characters")
        String brand,

        UUID categoryId
) {
}