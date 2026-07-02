package com.duc.order_payment_service.payment.dto.response;

import java.util.Map;
import java.util.UUID;

public record CheckoutPaymentResponse(
        UUID orderId,
        String orderCode,
        UUID paymentTransactionId,
        String paymentMethod,
        String provider,
        String status,
        String transactionRef,
        String paymentUrl,
        String qrCodeUrl,
        Map<String, Object> metadata
) {
}
