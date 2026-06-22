package com.duc.commerce_core_service.customer.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateCustomerAddressRequest(
        @NotNull(message = "Customer id is required")
        UUID customerId,

        @NotBlank(message = "Receiver name is required")
        String receiverName,

        @NotBlank(message = "Receiver phone is required")
        @Size(max = 30, message = "Receiver phone must not exceed 30 characters")
        String receiverPhone,

        String province,
        String district,
        String ward,

        @NotBlank(message = "Address line is required")
        String addressLine,

        Boolean defaultAddress
) {
}
