package com.duc.commerce_core_service.customer.dto.request;

import jakarta.validation.constraints.Size;

public record CreateCustomerRequest(
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,

        String email,
        String fullName
) {
}
