package com.duc.commerce_core_service.rbac.dto.request;

public record PermissionSearchRequest(
        String keyword,
        Integer page,
        Integer pageSize
) {
}
