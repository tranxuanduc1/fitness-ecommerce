package com.duc.commerce_core_service.cart.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateGuestCartRequest(
        @NotBlank(message = "Guest token is required")
        String guestToken
) {
}
