package com.duc.commerce_core_service.checkout.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record PrepareCheckoutRequest(
        @NotBlank(message = "Idempotency key is required")
        @Size(max = 100, message = "Idempotency key must not exceed 100 characters")
        String idempotencyKey,

        @NotNull(message = "Cart id is required")
        UUID cartId,

        UUID customerId,

        UUID addressId,

        @PositiveOrZero(message = "Shipping fee must be zero or greater")
        BigDecimal shippingFee,

        @PositiveOrZero(message = "Install fee must be zero or greater")
        BigDecimal installFee,

        OffsetDateTime expiresAt
) {
}
