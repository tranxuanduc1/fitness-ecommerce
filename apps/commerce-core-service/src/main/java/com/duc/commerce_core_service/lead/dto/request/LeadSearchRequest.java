package com.duc.commerce_core_service.lead.dto.request;

import com.duc.commerce_core_service.lead.enums.LeadStatus;

import java.util.UUID;

public record LeadSearchRequest(
        UUID customerId,
        LeadStatus status,
        String phone,
        String email,
        String productCode,
        Integer page,
        Integer pageSize
) {
}
