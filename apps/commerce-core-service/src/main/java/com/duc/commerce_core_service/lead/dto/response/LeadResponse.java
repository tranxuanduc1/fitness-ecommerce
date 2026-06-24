package com.duc.commerce_core_service.lead.dto.response;

import com.duc.commerce_core_service.lead.enums.LeadStatus;

import java.time.OffsetDateTime;
import java.util.UUID;

public record LeadResponse(
        UUID id,
        UUID customerId,
        String fullName,
        String phone,
        String email,
        String productCode,
        String message,
        LeadStatus status,
        String assignedSalesCode,
        String utmSource,
        String utmMedium,
        String utmCampaign,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
