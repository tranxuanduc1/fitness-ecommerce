package com.duc.order_payment_service.integration.commerce_core.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CheckoutOrderSnapshotResponse(
        UUID checkoutSessionId,
        String sessionCode,
        String status,
        UUID cartId,
        UUID customerId,
        String customerName,
        String customerPhone,
        String customerEmail,
        BigDecimal subtotalAmount,
        BigDecimal discountAmount,
        BigDecimal shippingFee,
        BigDecimal installFee,
        BigDecimal totalAmount,
        String currency,
        CheckoutOrderAddressSnapshotResponse shippingAddress,
        OffsetDateTime reservedUntil,
        OffsetDateTime expiresAt,
        List<CheckoutOrderSnapshotItem> items
) {
}
