package com.duc.commerce_core_service.checkout.dto.request;

import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;

import java.util.UUID;

public record CheckoutSessionSearchRequest(
        UUID cartId,
        UUID customerId,
        CheckoutSessionStatus status,
        Integer page,
        Integer pageSize
) {
}
