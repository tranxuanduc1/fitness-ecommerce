package com.duc.commerce_core_service.promotion.entity;

import com.duc.commerce_core_service.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "coupon_usages")
public class CouponUsage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "coupon_id", nullable = false)
    private Coupon coupon;

    @Column(name = "customer_id")
    private UUID customerId;

    @Column(name = "cart_id")
    private UUID cartId;

    @Column(name = "checkout_session_id")
    private UUID checkoutSessionId;

    @Column(name = "used_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal usedAmount;

    @Column(name = "used_at", nullable = false)
    private OffsetDateTime usedAt;

}
