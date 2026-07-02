package com.duc.commerce_core_service.checkout.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateCheckoutSessionRequest(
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
