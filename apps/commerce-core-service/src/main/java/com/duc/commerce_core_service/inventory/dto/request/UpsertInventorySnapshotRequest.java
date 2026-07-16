package com.duc.commerce_core_service.inventory.dto.request;

import com.duc.commerce_core_service.inventory.enums.InventorySource;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record UpsertInventorySnapshotRequest(
        @NotNull(message = "SKU id is required")
        UUID skuId,

        String warehouseCode,

        @Min(value = 0, message = "Total stock must be zero or greater")
        Integer totalStock,

        @Min(value = 0, message = "Reserved stock must be zero or greater")
        Integer reservedStock,

        @Min(value = 0, message = "Safety stock must be zero or greater")
        Integer safetyStock,

        InventorySource source
) {
}
