package com.duc.commerce_core_service.rbac.dto.request;

import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateAdminUserStatusRequest(
        @NotNull(message = "Status is required")
        AdminUserStatus status
) {
}
