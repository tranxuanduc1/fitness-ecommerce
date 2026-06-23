package com.duc.commerce_core_service.inventory.entity;

import com.duc.commerce_core_service.cart.entity.Cart;
import com.duc.commerce_core_service.checkout.entity.CheckoutSession;
import com.duc.commerce_core_service.common.entity.BaseEntity;
import com.duc.commerce_core_service.inventory.enums.StockReservationStatus;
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
@Table(name = "stock_reservations")
public class StockReservation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "checkout_session_id", nullable = false)
    private CheckoutSession checkoutSession;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cart_id", nullable = false)
    private Cart cart;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sku_id", nullable = false)
    private Sku sku;

    @Column(nullable = false)
    private Integer quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private StockReservationStatus status = StockReservationStatus.ACTIVE;

    @Column(name = "reserved_until", nullable = false)
    private OffsetDateTime reservedUntil;
}
