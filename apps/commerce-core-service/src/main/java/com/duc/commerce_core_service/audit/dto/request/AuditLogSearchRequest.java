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
}
