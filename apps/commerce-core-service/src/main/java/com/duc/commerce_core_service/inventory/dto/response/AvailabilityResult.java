package com.duc.commerce_core_service.inventory.dto.response;

import com.duc.commerce_core_service.inventory.enums.AvailabilityStatus;

import java.util.UUID;

public record AvailabilityResult(
        UUID skuId,
        int d365Stock,
        int safetyStock,
        int campaignReservedStock,
        int pendingReservedStock,
        int availableStock,
        AvailabilityStatus status
) {
}
