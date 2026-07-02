package com.duc.order_payment_service.payment.dto.response;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record PaymentWebhookLogResponse(
        UUID id,
        String provider,
        String orderCode,
        String transactionRef,
        boolean signatureValid,
        String status,
        Map<String, Object> rawPayload,
        Map<String, Object> normalizedPayload,
        String errorMessage,
        OffsetDateTime receivedAt,
        OffsetDateTime processedAt
) {
}
