package com.duc.order_payment_service.payment.provider;

import java.util.Map;

public record WebhookNormalizationResult(
        String provider,
        String orderCode,
        String transactionRef,
        String providerTransactionId,
        String status,
        boolean signatureValid,
        Map<String, Object> normalizedPayload,
        String errorMessage
) {
}
