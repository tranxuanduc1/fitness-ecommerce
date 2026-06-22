package com.duc.commerce_core_service.inventory.entity;

import com.duc.commerce_core_service.common.entity.SoftDeletableEntity;
import com.duc.commerce_core_service.inventory.enums.VirtualStockRuleStatus;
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
@Table(name = "virtual_stock_rules")
public class VirtualStockRule extends SoftDeletableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sku_id", nullable = false)
    private Sku sku;

    @Column(name = "rule_name", nullable = false)
    private String ruleName;

    @Column(name = "safety_stock", nullable = false)
    private Integer safetyStock = 0;

    @Column(name = "campaign_reserved_stock", nullable = false)
    private Integer campaignReservedStock = 0;

    @Column(name = "max_sellable_stock")
    private Integer maxSellableStock;

    @Column(name = "starts_at")
    private OffsetDateTime startsAt;

    @Column(name = "ends_at")
    private OffsetDateTime endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private VirtualStockRuleStatus status = VirtualStockRuleStatus.ACTIVE;

}
