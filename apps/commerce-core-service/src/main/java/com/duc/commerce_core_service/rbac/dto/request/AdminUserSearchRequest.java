package com.duc.commerce_core_service.rbac.dto.request;

import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;

public record AdminUserSearchRequest(
        String keyword,
        AdminUserStatus status,
        Integer page,
        Integer pageSize
) {
}
