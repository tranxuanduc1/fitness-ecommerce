package com.duc.commerce_core_service.rbac.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreatePermissionRequest(
        @NotBlank(message = "Permission code is required")
        @Size(max = 100, message = "Permission code must not exceed 100 characters")
        String permissionCode,

        @NotBlank(message = "Name is required")
        String name,

        String description
) {
}
