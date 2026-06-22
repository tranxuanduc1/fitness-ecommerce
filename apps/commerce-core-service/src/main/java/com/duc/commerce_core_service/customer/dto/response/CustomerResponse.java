package com.duc.commerce_core_service.customer.dto.response;

import com.duc.commerce_core_service.customer.enums.CustomerStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CustomerResponse(
        UUID id,
        String phone,
        String email,
        String fullName,
        CustomerStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
