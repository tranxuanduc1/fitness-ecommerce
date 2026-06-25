package com.duc.commerce_core_service.cart.entity;

import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.common.entity.BaseEntity;
import com.duc.commerce_core_service.customer.entity.Customer;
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
@Table(name = "carts")
public class Cart extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Column(name = "guest_token")
    private String guestToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private CartStatus status = CartStatus.ACTIVE;

    @Column(name = "coupon_code", length = 100)
    private String couponCode;

    @Column(name = "subtotal_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(name = "item_discount_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal itemDiscountAmount = BigDecimal.ZERO;

    @Column(name = "cart_discount_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal cartDiscountAmount = BigDecimal.ZERO;

    @Column(name = "total_discount_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalDiscountAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

    @Version
    @Column(nullable = false)
    private Long version;

    public void touch() {
        setUpdatedAt(OffsetDateTime.now());
    }

}
