package com.duc.commerce_core_service.rbac.dto.response;

import java.util.UUID;

public record PermissionSummaryResponse(
        UUID id,
        String permissionCode,
        String name
) {
}
