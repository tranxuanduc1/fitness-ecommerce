package com.duc.commerce_core_service.rbac.dto.response;

import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

public record AdminUserResponse(
        UUID id,
        String email,
        String fullName,
        AdminUserStatus status,
        Set<RoleSummaryResponse> roles,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
