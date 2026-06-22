package com.duc.commerce_core_service.inventory.repository;

import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, UUID> {

    List<InventorySnapshot> findBySkuId(UUID skuId);

    Optional<InventorySnapshot> findBySkuIdAndWarehouseCode(UUID skuId, String warehouseCode);

    Page<InventorySnapshot> findByWarehouseCode(String warehouseCode, Pageable pageable);

    Page<InventorySnapshot> findBySource(InventorySource source, Pageable pageable);
}
