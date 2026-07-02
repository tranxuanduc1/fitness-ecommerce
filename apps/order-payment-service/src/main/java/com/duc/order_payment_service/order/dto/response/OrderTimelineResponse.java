package com.duc.order_payment_service.order.dto.response;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record OrderTimelineResponse(
        UUID id,
        UUID orderId,
        String status,
        String message,
        String actorType,
        UUID actorId,
        Map<String, Object> metadata,
        OffsetDateTime createdAt
) {
}
