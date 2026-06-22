package com.duc.commerce_core_service.customer.dto.request;

import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateCustomerStatusRequest(
        @NotNull(message = "Status is required")
        CustomerStatus status
) {
}
