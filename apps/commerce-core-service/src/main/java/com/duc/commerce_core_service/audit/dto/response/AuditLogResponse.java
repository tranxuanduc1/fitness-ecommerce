package com.duc.commerce_core_service.audit.dto.response;

import com.duc.commerce_core_service.audit.enums.AuditActorType;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        UUID actorId,
        String actorEmail,
        AuditActorType actorType,
        String action,
        String resourceType,
        UUID resourceId,
        Map<String, Object> beforeData,
        Map<String, Object> afterData,
        String ipAddress,
        String userAgent,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
) {
}
