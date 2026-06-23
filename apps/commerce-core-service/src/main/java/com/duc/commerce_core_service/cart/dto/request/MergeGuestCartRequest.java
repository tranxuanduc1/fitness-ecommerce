package com.duc.commerce_core_service.cart.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record MergeGuestCartRequest(
        @NotNull(message = "Customer id is required")
        UUID customerId,

        @NotBlank(message = "Guest token is required")
        String guestToken
) {
}
