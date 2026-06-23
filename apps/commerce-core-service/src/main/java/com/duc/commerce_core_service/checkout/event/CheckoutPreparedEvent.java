package com.duc.commerce_core_service.checkout.event;

import java.util.UUID;

public record CheckoutPreparedEvent(
        UUID checkoutSessionId,
        UUID cartId
) {
}
