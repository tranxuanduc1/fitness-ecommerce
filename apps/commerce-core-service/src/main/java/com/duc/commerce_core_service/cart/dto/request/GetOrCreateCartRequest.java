package com.duc.commerce_core_service.cart.dto.request;

import java.util.UUID;

public record GetOrCreateCartRequest(
        UUID customerId,
        String guestToken
) {
}
