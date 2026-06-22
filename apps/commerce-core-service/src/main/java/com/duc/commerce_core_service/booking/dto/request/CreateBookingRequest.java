package com.duc.commerce_core_service.booking.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;
import java.util.UUID;

public record CreateBookingRequest(
        UUID customerId,

        @NotBlank(message = "Full name is required")
        String fullName,

        @NotBlank(message = "Phone is required")
        @Size(max = 30, message = "Phone must not exceed 30 characters")
        String phone,

        String email,
        String showroomCode,
        OffsetDateTime preferredTime,
        String note,
        String utmSource,
        String utmMedium,
        String utmCampaign
) {
}
