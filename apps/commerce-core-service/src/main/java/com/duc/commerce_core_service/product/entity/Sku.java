package com.duc.commerce_core_service.product.entity;

import com.duc.commerce_core_service.common.entity.SoftDeletableEntity;
import com.duc.commerce_core_service.product.enums.CurrencyCode;
import com.duc.commerce_core_service.product.enums.PriceSource;
import com.duc.commerce_core_service.product.enums.SkuStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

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

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", length = 10)
    private CurrencyCode currency = CurrencyCode.VND;

    @Column(name = "base_price", precision = 18, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "sale_price", precision = 18, scale = 2)
    private BigDecimal salePrice;

    @Column(name = "effective_from")
    private OffsetDateTime effectiveFrom;

    @Column(name = "effective_to")
    private OffsetDateTime effectiveTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "price_source", length = 50)
    private PriceSource priceSource = PriceSource.MANUAL;

}
