package com.duc.commerce_core_service.cart.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CartItemResponse(
        UUID id,
        UUID cartId,
        UUID skuId,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal promotionDiscountAmount,
        BigDecimal lineTotal,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
