package com.duc.commerce_core_service.checkout.dto.response;

import java.math.BigDecimal;
import java.util.UUID;

public record InternalCheckoutOrderItemResponse(
        UUID skuId,
        String skuCode,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
