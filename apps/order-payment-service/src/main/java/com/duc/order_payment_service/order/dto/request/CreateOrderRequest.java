package com.duc.order_payment_service.order.dto.request;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import jakarta.validation.Valid;

public record CreateOrderRequest(
        UUID checkoutSessionId,
        UUID customerId,
        String customerName,
        String customerPhone,
        String customerEmail,
        Map<String, Object> shippingAddress,
        String customerNote,
        String currency,
        Long shippingFee,
        @jakarta.validation.constraints.NotBlank String paymentMethod,
        String provider,
        @Valid List<OrderItemRequest> items
) {
}
