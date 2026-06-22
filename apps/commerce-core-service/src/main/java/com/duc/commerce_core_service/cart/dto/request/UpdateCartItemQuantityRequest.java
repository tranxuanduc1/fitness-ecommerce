package com.duc.commerce_core_service.cart.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpdateCartItemQuantityRequest(
        @NotNull(message = "SKU id is required")
        UUID skuId,

        int quantity
) {
}
