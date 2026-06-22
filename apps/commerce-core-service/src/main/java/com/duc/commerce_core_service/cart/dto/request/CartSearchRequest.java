package com.duc.commerce_core_service.cart.dto.request;

import com.duc.commerce_core_service.cart.enums.CartStatus;

public record CartSearchRequest(
        CartStatus status,
        Integer page,
        Integer pageSize
) {
}
