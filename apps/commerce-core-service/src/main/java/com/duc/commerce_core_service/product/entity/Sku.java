package com.duc.commerce_core_service.product.entity;

import com.duc.commerce_core_service.common.entity.SoftDeletableEntity;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "skus")
public class Sku extends SoftDeletableEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private ProductCommercial product;

    @Column(name = "sku_code", nullable = false, unique = true, length = 100)
    private String skuCode;

    private String barcode;

    @Column(nullable = false)
    private String name;

    private String color;

    private String size;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private SkuStatus status = SkuStatus.ACTIVE;

    @Column(name = "is_sellable", nullable = false)
    private Boolean sellable = true;

}
