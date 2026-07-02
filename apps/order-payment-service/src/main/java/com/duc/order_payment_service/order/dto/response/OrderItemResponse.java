package com.duc.order_payment_service.order.dto.response;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record OrderItemResponse(
        UUID id,
        UUID orderId,
        String sku,
        String productName,
        String productSlug,
        String thumbnailUrl,
        Integer quantity,
        Long unitPrice,
        Long discountAmount,
        Long lineTotal,
        Map<String, Object> metadata,
        OffsetDateTime createdAt
) {
}
