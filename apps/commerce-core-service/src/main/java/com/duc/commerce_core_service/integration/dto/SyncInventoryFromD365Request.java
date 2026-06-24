package com.duc.commerce_core_service.integration.dto;

import java.time.OffsetDateTime;

public record SyncInventoryFromD365Request(
        String skuCode,
        String warehouseCode,
        Integer d365Stock,
        Integer reservedStock,
        Integer safetyStock,
        OffsetDateTime syncedAt
) {
}
