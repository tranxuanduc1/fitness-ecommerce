package com.duc.commerce_core_service.customer.dto.request;

import java.util.UUID;

public record CustomerAddressSearchRequest(
        UUID customerId,
        String receiverPhone,
        Integer page,
        Integer pageSize
) {
}
