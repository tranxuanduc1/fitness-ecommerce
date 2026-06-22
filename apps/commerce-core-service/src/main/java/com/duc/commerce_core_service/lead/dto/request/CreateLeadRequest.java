package com.duc.commerce_core_service.lead.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateLeadRequest(
        UUID customerId,

        @NotBlank(message = "Full name is required")
        String fullName,

        @NotBlank(message = "Phone is required")
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,

        String email,
        String productCode,
        String message,
        String utmSource,
        String utmMedium,
        String utmCampaign
) {
}
