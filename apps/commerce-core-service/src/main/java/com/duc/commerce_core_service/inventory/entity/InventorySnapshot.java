package com.duc.commerce_core_service.inventory.entity;

import com.duc.commerce_core_service.common.entity.BaseEntity;
import com.duc.commerce_core_service.inventory.enums.InventorySource;
import com.duc.commerce_core_service.product.entity.Sku;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.OffsetDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "inventory_snapshots")
public class InventorySnapshot extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sku_id", nullable = false)
    private Sku sku;

    @Column(name = "warehouse_code", length = 100)
    private String warehouseCode;

    @Column(name = "total_stock", nullable = false)
    private Integer totalStock = 0;

    @Column(name = "reserved_stock", nullable = false)
    private Integer reservedStock = 0;

    @Column(name = "safety_stock", nullable = false)
    private Integer safetyStock = 0;

    @Column(name = "available_stock", nullable = false)
    private Integer availableStock = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private InventorySource source = InventorySource.MANUAL;

    @Column(name = "synced_at", nullable = false)
    private OffsetDateTime syncedAt;

}
