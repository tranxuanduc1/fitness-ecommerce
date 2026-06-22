package com.duc.commerce_core_service.checkout.dto.request;

import jakarta.validation.constraints.NotNull;

import java.time.OffsetDateTime;

public record ReserveCheckoutSessionRequest(
        @NotNull(message = "Reserved until is required")
        OffsetDateTime reservedUntil
) {
}
