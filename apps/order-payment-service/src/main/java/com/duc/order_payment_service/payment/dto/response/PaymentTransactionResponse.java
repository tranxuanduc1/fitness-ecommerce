package com.duc.order_payment_service.payment.dto.response;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record PaymentTransactionResponse(
        UUID id,
        UUID orderId,
        String paymentMethod,
        String provider,
        Long amount,
        String currency,
        String status,
        String transactionRef,
        String providerTransactionId,
        String paymentUrl,
        String qrCodeUrl,
        OffsetDateTime paidAt,
        OffsetDateTime expiredAt,
        String failedReason,
        Map<String, Object> metadata,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
