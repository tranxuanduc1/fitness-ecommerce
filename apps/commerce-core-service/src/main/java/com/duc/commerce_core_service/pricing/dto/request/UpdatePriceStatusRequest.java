package com.duc.commerce_core_service.pricing.dto.request;

import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import jakarta.validation.constraints.NotNull;

public record UpdatePriceStatusRequest(
        @NotNull(message = "Status is required")
        PriceStatus status
) {
}
