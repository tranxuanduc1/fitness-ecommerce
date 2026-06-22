package com.duc.commerce_core_service.rbac.dto.response;

import java.util.UUID;

public record RoleSummaryResponse(
        UUID id,
        String roleCode,
        String name
) {
}
