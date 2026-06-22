package com.duc.commerce_core_service.audit.dto.request;

import com.duc.commerce_core_service.audit.enums.AuditActorType;

import java.util.UUID;

public record AuditLogSearchRequest(
        UUID actorId,
        AuditActorType actorType,
        String action,
        String resourceType,
        UUID resourceId,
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
