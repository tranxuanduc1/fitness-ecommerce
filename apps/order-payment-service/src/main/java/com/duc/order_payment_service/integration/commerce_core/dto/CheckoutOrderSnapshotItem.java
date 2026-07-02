package com.duc.order_payment_service.integration.commerce_core.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record CheckoutOrderSnapshotItem(
        UUID skuId,
        String skuCode,
        String productName,
        Integer quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal
) {
}
