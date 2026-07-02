package com.duc.order_payment_service.integration.commerce_core.dto;

import java.util.UUID;

public record CheckoutOrderAddressSnapshotResponse(
        UUID addressId,
        String receiverName,
        String receiverPhone,
        String province,
        String district,
        String ward,
        String addressLine
) {
}
