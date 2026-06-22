package com.duc.commerce_core_service.rbac.mapper;

import com.duc.commerce_core_service.rbac.dto.request.CreateAdminUserRequest;
import com.duc.commerce_core_service.rbac.dto.response.AdminUserResponse;
import com.duc.commerce_core_service.rbac.entity.AdminUser;
import com.duc.commerce_core_service.rbac.entity.Role;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AdminUserMapper {

    private final RoleMapper roleMapper;

    public AdminUserMapper(RoleMapper roleMapper) {
        this.roleMapper = roleMapper;
    }

    public AdminUser toEntity(CreateAdminUserRequest request, Set<Role> roles) {
        AdminUser user = new AdminUser();
        user.setEmail(request.email());
        user.setFullName(request.fullName());
        user.setPasswordHash(request.passwordHash());
        user.setStatus(AdminUserStatus.ACTIVE);
        if (roles != null) {
            user.getRoles().addAll(roles);
        }
        return user;
    }

    public AdminUserResponse toResponse(AdminUser user) {
        return new AdminUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getStatus(),
                user.getRoles().stream()
                        .map(roleMapper::toSummaryResponse)
                        .collect(Collectors.toSet()),
                user.getCreatedAt(),
                user.getUpdatedAt()
        );
    }
}
