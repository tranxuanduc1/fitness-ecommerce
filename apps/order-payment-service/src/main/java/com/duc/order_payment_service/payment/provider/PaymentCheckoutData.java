package com.duc.order_payment_service.payment.provider;

import java.time.OffsetDateTime;
import java.util.Map;

public record PaymentCheckoutData(
        String transactionRef,
        String providerTransactionId,
        String paymentUrl,
        String qrCodeUrl,
        OffsetDateTime expiredAt,
        Map<String, Object> metadata
) {
}
