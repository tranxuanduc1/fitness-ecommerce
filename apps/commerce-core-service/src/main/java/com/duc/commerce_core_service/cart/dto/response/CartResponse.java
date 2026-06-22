package com.duc.commerce_core_service.cart.dto.response;

import com.duc.commerce_core_service.cart.enums.CartStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record CartResponse(
        UUID id,
        UUID customerId,
        String guestToken,
        CartStatus status,
        String couponCode,
        BigDecimal subtotalAmount,
        BigDecimal itemDiscountAmount,
        BigDecimal cartDiscountAmount,
        BigDecimal totalDiscountAmount,
        BigDecimal totalAmount,
        OffsetDateTime expiresAt,
        List<CartItemResponse> items,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
