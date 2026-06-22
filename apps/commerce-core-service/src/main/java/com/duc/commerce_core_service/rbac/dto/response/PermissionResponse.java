package com.duc.commerce_core_service.rbac.dto.response;

import java.time.OffsetDateTime;
import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String permissionCode,
        String name,
        String description,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
