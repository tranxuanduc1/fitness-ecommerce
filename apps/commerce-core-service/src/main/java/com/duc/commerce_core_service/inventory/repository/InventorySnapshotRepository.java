package com.duc.commerce_core_service.inventory.repository;

import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, UUID> {

    List<InventorySnapshot> findBySkuId(UUID skuId);

    Optional<InventorySnapshot> findBySkuIdAndWarehouseCode(UUID skuId, String warehouseCode);

    @Query("""
            SELECT COALESCE(SUM(i.d365Stock), 0)
            FROM InventorySnapshot i
            WHERE i.sku.id = :skuId
            """)
    int sumD365StockBySkuId(@Param("skuId") UUID skuId);

    Page<InventorySnapshot> findByWarehouseCode(String warehouseCode, Pageable pageable);

    Page<InventorySnapshot> findBySource(InventorySource source, Pageable pageable);

    @Query("""
            SELECT i
            FROM InventorySnapshot i
            WHERE (:warehouseCode IS NULL OR :warehouseCode = '' OR i.warehouseCode = :warehouseCode)
              AND (:source IS NULL OR i.source = :source)
            """)
    Page<InventorySnapshot> search(
            @Param("warehouseCode") String warehouseCode,
            @Param("source") InventorySource source,
            Pageable pageable
    );
}
