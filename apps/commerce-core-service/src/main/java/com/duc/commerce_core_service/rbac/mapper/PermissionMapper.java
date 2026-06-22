package com.duc.commerce_core_service.rbac.mapper;

import com.duc.commerce_core_service.rbac.dto.request.CreatePermissionRequest;
import com.duc.commerce_core_service.rbac.dto.response.PermissionResponse;
import com.duc.commerce_core_service.rbac.dto.response.PermissionSummaryResponse;
import com.duc.commerce_core_service.rbac.entity.Permission;
import org.springframework.stereotype.Component;

@Component
public class PermissionMapper {

    public Permission toEntity(CreatePermissionRequest request) {
        Permission permission = new Permission();
        permission.setPermissionCode(request.permissionCode());
        permission.setName(request.name());
        permission.setDescription(request.description());
        return permission;
    }

    public PermissionResponse toResponse(Permission permission) {
        return new PermissionResponse(
                permission.getId(),
                permission.getPermissionCode(),
                permission.getName(),
                permission.getDescription(),
                permission.getCreatedAt(),
                permission.getUpdatedAt()
        );
    }

    public PermissionSummaryResponse toSummaryResponse(Permission permission) {
        return new PermissionSummaryResponse(
                permission.getId(),
                permission.getPermissionCode(),
                permission.getName()
        );
    }
}
