package com.duc.commerce_core_service.inventory.repository;

import com.duc.commerce_core_service.inventory.entity.InventorySnapshot;
import com.duc.commerce_core_service.inventory.enums.InventorySource;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventorySnapshotRepository extends JpaRepository<InventorySnapshot, UUID> {

    List<InventorySnapshot> findBySkuId(UUID skuId);

    List<InventorySnapshot> findBySkuIdOrderBySyncedAtDescCreatedAtDesc(UUID skuId);

    Optional<InventorySnapshot> findTopBySkuIdAndWarehouseCodeOrderBySyncedAtDescCreatedAtDesc(UUID skuId, String warehouseCode);

    boolean existsBySkuIdAndWarehouseCodeAndSourceAndSyncedAt(UUID skuId, String warehouseCode, InventorySource source, java.time.OffsetDateTime syncedAt);

    @Query("""
            SELECT COALESCE(SUM(i.totalStock), 0)
            FROM InventorySnapshot i
            WHERE i.sku.id = :skuId
            """)
    int sumTotalStockBySkuId(@Param("skuId") UUID skuId);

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

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT i
            FROM InventorySnapshot i
            WHERE i.sku.id = :skuId
            ORDER BY i.syncedAt DESC, i.createdAt DESC
            """)
    List<InventorySnapshot> findBySkuIdForUpdate(@Param("skuId") UUID skuId);
}
