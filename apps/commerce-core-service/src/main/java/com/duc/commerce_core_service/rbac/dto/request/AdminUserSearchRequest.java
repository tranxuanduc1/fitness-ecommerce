package com.duc.commerce_core_service.rbac.dto.request;

import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;

public record AdminUserSearchRequest(
        String keyword,
        AdminUserStatus status,
        Integer page,
        Integer pageSize
) {

    public int getPageOrDefault() {
        if (page == null || page < 1) {
            return 1;
        }

        return page;
    }

    public int getPageSizeOrDefault() {
        if (pageSize == null || pageSize < 1) {
            return 20;
        }

        return Math.min(pageSize, 100);
    }
}
