package com.duc.order_payment_service.payment.dto.request;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CheckoutPaymentRequest(
        @NotNull UUID orderId,
        @NotBlank String paymentMethod,
        String provider,
        Map<String, Object> metadata
) {
}
