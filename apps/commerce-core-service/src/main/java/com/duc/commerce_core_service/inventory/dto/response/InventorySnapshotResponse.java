package com.duc.commerce_core_service.inventory.dto.response;

import com.duc.commerce_core_service.inventory.enums.InventorySource;

import java.time.OffsetDateTime;
import java.util.UUID;

public record InventorySnapshotResponse(
        UUID id,
        UUID skuId,
        String warehouseCode,
        Integer totalStock,
        Integer reservedStock,
        Integer safetyStock,
        Integer availableStock,
        InventorySource source,
        OffsetDateTime syncedAt,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
