package com.duc.commerce_core_service.inventory.dto.request;

import com.duc.commerce_core_service.inventory.enums.InventorySource;

public record InventorySnapshotSearchRequest(
        String warehouseCode,
        InventorySource source,
        Integer page,
        Integer pageSize
) {
}
