package com.duc.commerce_core_service.rbac.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Set;
import java.util.UUID;

public record CreateRoleRequest(
        @NotBlank(message = "Role code is required")
        @Size(max = 100, message = "Role code must not exceed 100 characters")
        String roleCode,

        @NotBlank(message = "Name is required")
        String name,

        String description,
        Set<UUID> permissionIds
) {
}
