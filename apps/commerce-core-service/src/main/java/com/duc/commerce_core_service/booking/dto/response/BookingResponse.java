package com.duc.commerce_core_service.booking.dto.response;

import com.duc.commerce_core_service.booking.enums.BookingStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record BookingResponse(
        UUID id,
        UUID customerId,
        String fullName,
        String phone,
        String email,
        String showroomCode,
        OffsetDateTime preferredTime,
        String note,
        BookingStatus status,
        String utmSource,
        String utmMedium,
        String utmCampaign,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
