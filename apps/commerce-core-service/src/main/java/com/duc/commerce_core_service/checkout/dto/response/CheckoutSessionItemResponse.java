package com.duc.commerce_core_service.checkout.dto.response;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

public record CheckoutSessionItemResponse(
        UUID id,
        UUID checkoutSessionId,
        UUID skuId,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal promotionDiscountAmount,
        BigDecimal lineTotal,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
