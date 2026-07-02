package com.duc.order_payment_service.order.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record OrderSummaryResponse(
        UUID id,
        String orderCode,
        UUID checkoutSessionId,
        UUID customerId,
        String customerName,
        String customerPhone,
        String customerEmail,
        String status,
        String paymentStatus,
        Long grandTotal,
        String currency,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
