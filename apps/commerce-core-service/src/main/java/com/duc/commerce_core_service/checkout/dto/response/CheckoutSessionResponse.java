package com.duc.commerce_core_service.checkout.dto.response;

import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CheckoutSessionResponse(
        UUID id,
        UUID cartId,
        UUID customerId,
        String sessionCode,
        CheckoutSessionStatus status,
        BigDecimal subtotalAmount,
        BigDecimal discountAmount,
        BigDecimal shippingFee,
        BigDecimal installFee,
        BigDecimal totalAmount,
        String couponCode,
        CheckoutSessionAddressResponse shippingAddress,
        OffsetDateTime reservedUntil,
        OffsetDateTime expiresAt,
        List<CheckoutSessionItemResponse> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
