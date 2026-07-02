package com.duc.order_payment_service.integration.commerce_core.dto;

public record CommerceCoreApiResponse<T>(
        boolean success,
        T data,
        Meta meta
) {
    public record Meta(
            String timestamp
    ) {
    }
}
