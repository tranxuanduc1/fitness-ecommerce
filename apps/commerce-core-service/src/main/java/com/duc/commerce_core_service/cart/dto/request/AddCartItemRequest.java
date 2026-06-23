package com.duc.commerce_core_service.cart.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddCartItemRequest(
        UUID cartId,

        UUID customerId,

        String guestToken,

        @NotNull(message = "SKU id is required")
        UUID skuId,

        @Min(value = 1, message = "Quantity must be greater than zero")
        int quantity
) {
}
