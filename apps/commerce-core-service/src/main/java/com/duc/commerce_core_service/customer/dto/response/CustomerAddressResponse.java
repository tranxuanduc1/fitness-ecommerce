package com.duc.commerce_core_service.customer.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CustomerAddressResponse(
        UUID id,
        UUID customerId,
        String receiverName,
        String receiverPhone,
        String province,
        String district,
        String ward,
        String addressLine,
        Boolean defaultAddress,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
