package com.duc.commerce_core_service.inventory.mapper;

import com.duc.commerce_core_service.inventory.dto.response.InventorySnapshotResponse;
import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import org.springframework.stereotype.Component;

@Component
public class InventorySnapshotMapper {

    public InventorySnapshotResponse toResponse(InventorySnapshot snapshot) {
        return new InventorySnapshotResponse(
                snapshot.getId(),
                snapshot.getSku().getId(),
                snapshot.getWarehouseCode(),
                snapshot.getTotalStock(),
                snapshot.getReservedStock(),
                snapshot.getSafetyStock(),
                snapshot.getAvailableStock(),
                snapshot.getSource(),
                snapshot.getSyncedAt(),
                snapshot.getCreatedAt(),
                snapshot.getUpdatedAt()
        );
    }
}
