package com.duc.order_payment_service.payment.dto.response;

public record PaymentWebhookProcessingResponse(
        String provider,
        String status,
        boolean signatureValid,
        String orderCode,
        String transactionRef,
        String message
) {
}
