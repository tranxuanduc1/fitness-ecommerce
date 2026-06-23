package com.duc.commerce_core_service.cart.event;

import java.util.UUID;

public record CartUpdatedEvent(
        UUID cartId
) {
}
