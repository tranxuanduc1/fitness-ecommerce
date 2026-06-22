package com.duc.commerce_core_service.inventory.dto.request;

import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateVirtualStockRuleStatusRequest(
        @NotNull(message = "Status is required")
        VirtualStockRuleStatus status
) {
}
