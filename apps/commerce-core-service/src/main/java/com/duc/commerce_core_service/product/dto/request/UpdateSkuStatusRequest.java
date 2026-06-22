package com.duc.commerce_core_service.product.dto.request;

import com.duc.commerce_core_service.product.enums.SkuStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateSkuStatusRequest(
        @NotNull(message = "Status is required")
        SkuStatus status
) {
}
