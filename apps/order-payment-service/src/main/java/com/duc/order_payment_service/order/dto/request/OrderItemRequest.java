package com.duc.order_payment_service.order.dto.request;

import java.util.Map;
import java.util.UUID;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record OrderItemRequest(
        @NotBlank String sku,
        @NotBlank String productName,
        String productSlug,
        String thumbnailUrl,
        @NotNull @Min(1) Integer quantity,
        @NotNull @Min(0) Long unitPrice,
        @NotNull @Min(0) Long discountAmount,
        Map<String, Object> metadata
) {
}
