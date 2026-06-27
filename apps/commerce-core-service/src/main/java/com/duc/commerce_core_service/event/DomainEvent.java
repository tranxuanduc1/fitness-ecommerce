package com.duc.commerce_core_service.event;

import java.time.OffsetDateTime;

public record DomainEvent(
        String eventId,
        String eventType,
        int version,
        String source,
        OffsetDateTime occurredAt,
        String traceId,
        String correlationId,
        String idempotencyKey,
        Object data
) {
}
