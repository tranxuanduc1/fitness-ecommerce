package com.duc.commerce_core_service.checkout.dto.response;

import java.util.UUID;

public record CheckoutSessionAddressResponse(
        UUID addressId,
        String receiverName,
        String receiverPhone,
        String province,
        String district,
        String ward,
        String addressLine
) {
}
