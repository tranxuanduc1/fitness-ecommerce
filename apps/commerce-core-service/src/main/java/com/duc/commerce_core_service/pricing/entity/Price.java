package com.duc.commerce_core_service.pricing.entity;

import com.duc.commerce_core_service.common.entity.BaseEntity;
import com.duc.commerce_core_service.pricing.enums.CurrencyCode;
import com.duc.commerce_core_service.pricing.enums.PriceSource;
import com.duc.commerce_core_service.pricing.enums.PriceStatus;
import com.duc.commerce_core_service.product.entity.Sku;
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
@Table(name = "prices")
public class Price extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sku_id", nullable = false)
    private Sku sku;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private CurrencyCode currency = CurrencyCode.VND;

    @Column(name = "base_price", nullable = false, precision = 18, scale = 2)
    private BigDecimal basePrice;

    @Column(name = "sale_price", precision = 18, scale = 2)
    private BigDecimal salePrice;

    @Column(name = "effective_from", nullable = false)
    private OffsetDateTime effectiveFrom;

    @Column(name = "effective_to")
    private OffsetDateTime effectiveTo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private PriceSource source = PriceSource.D365;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private PriceStatus status = PriceStatus.ACTIVE;

}
