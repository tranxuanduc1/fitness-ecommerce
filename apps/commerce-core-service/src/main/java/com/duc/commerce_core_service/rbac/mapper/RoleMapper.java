package com.duc.commerce_core_service.rbac.mapper;

import com.duc.commerce_core_service.rbac.dto.request.CreateRoleRequest;
import com.duc.commerce_core_service.rbac.dto.response.RoleResponse;
import com.duc.commerce_core_service.rbac.dto.response.RoleSummaryResponse;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.entity.Role;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class RoleMapper {

    private final PermissionMapper permissionMapper;

    public RoleMapper(PermissionMapper permissionMapper) {
        this.permissionMapper = permissionMapper;
    }

    public Role toEntity(CreateRoleRequest request, Set<Permission> permissions) {
        Role role = new Role();
        role.setRoleCode(request.roleCode());
        role.setName(request.name());
        role.setDescription(request.description());
        if (permissions != null) {
            role.getPermissions().addAll(permissions);
        }
        return role;
    }

    public RoleResponse toResponse(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getRoleCode(),
                role.getName(),
                role.getDescription(),
                role.getPermissions().stream()
                        .map(permissionMapper::toSummaryResponse)
                        .collect(Collectors.toSet()),
                role.getCreatedAt(),
                role.getUpdatedAt()
        );
    }

    public RoleSummaryResponse toSummaryResponse(Role role) {
        return new RoleSummaryResponse(
                role.getId(),
                role.getRoleCode(),
                role.getName()
        );
    }
}
