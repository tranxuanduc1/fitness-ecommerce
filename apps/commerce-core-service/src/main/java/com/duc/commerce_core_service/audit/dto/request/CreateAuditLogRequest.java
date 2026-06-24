package com.duc.commerce_core_service.audit.dto.request;

import com.duc.commerce_core_service.audit.enums.AuditActorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

public record CreateAuditLogRequest(
        UUID actorId,
        String actorEmail,

        @NotNull(message = "Actor type is required")
        AuditActorType actorType,

        @NotBlank(message = "Action is required")
        @Size(max = 100, message = "Action must not exceed 100 characters")
        String action,

        @NotBlank(message = "Resource type is required")
        @Size(max = 100, message = "Resource type must not exceed 100 characters")
        String resourceType,

        UUID resourceId,
        Map<String, Object> beforeData,
        Map<String, Object> afterData,

        @Size(max = 100, message = "IP address must not exceed 100 characters")
        String ipAddress,

        String userAgent
) {
}
