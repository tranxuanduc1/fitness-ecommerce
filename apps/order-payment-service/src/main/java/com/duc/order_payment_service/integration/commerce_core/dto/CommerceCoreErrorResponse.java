package com.duc.order_payment_service.integration.commerce_core.dto;

public record CommerceCoreErrorResponse(
        boolean success,
        ErrorBody error,
        Meta meta
) {
    public record ErrorBody(
            String code,
            String message
    ) {
    }

    public record Meta(
            String timestamp
    ) {
    }
}
