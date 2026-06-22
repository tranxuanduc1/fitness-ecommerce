package com.duc.commerce_core_service.lead.dto.request;

import com.duc.commerce_core_service.lead.enums.LeadStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateLeadStatusRequest(
        @NotNull(message = "Status is required")
        LeadStatus status
) {
}
