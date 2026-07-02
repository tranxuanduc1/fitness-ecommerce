package com.duc.commerce_core_service.checkout.entity;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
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
@Table(name = "checkout_sessions")
public class CheckoutSession extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Column(name = "session_code", nullable = false, unique = true, length = 100)
    private String sessionCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private CheckoutSessionStatus status = CheckoutSessionStatus.PREPARED;

    @Column(name = "subtotal_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal subtotalAmount;

    @Column(name = "discount_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal discountAmount = BigDecimal.ZERO;

    @Column(name = "shipping_fee", nullable = false, precision = 18, scale = 2)
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Column(name = "install_fee", nullable = false, precision = 18, scale = 2)
    private BigDecimal installFee = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 18, scale = 2)
    private BigDecimal totalAmount;

    @Column(name = "coupon_code", length = 100)
    private String couponCode;

    @Column(name = "shipping_address_id")
    private java.util.UUID shippingAddressId;

    @Column(name = "receiver_name", length = 255)
    private String receiverName;

    @Column(name = "receiver_phone", length = 30)
    private String receiverPhone;

    @Column(name = "province")
    private String province;

    @Column(name = "district")
    private String district;

    @Column(name = "ward")
    private String ward;

    @Column(name = "address_line", columnDefinition = "TEXT")
    private String addressLine;

    @Column(name = "reserved_until")
    private OffsetDateTime reservedUntil;

    @Column(name = "expires_at")
    private OffsetDateTime expiresAt;

}
