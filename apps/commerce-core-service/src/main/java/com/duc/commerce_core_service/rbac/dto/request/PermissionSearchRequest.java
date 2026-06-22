package com.duc.commerce_core_service.rbac.dto.request;

public record PermissionSearchRequest(
        String keyword,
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
