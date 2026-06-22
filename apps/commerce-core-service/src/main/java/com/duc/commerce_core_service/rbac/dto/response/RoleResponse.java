package com.duc.commerce_core_service.rbac.dto.response;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String roleCode,
        String name,
        String description,
        Set<PermissionSummaryResponse> permissions,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
