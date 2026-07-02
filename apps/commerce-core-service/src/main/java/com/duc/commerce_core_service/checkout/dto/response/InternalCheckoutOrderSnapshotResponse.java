package com.duc.commerce_core_service.checkout.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record InternalCheckoutOrderSnapshotResponse(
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
        CheckoutSessionAddressResponse shippingAddress,
        OffsetDateTime reservedUntil,
        OffsetDateTime expiresAt,
        List<InternalCheckoutOrderItemResponse> items
) {
}
