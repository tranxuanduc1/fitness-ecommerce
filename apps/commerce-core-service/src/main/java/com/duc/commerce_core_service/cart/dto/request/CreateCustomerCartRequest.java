package com.duc.commerce_core_service.cart.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record CreateCustomerCartRequest(
        @NotNull(message = "Customer id is required")
        UUID customerId
) {
}
