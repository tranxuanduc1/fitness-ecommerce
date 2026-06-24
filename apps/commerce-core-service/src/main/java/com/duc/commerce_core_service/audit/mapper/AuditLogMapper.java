package com.duc.commerce_core_service.audit.mapper;

import com.duc.commerce_core_service.audit.dto.request.CreateAuditLogRequest;
import com.duc.commerce_core_service.audit.dto.response.AuditLogResponse;
import com.duc.commerce_core_service.audit.entity.AuditLog;
import org.springframework.stereotype.Component;

@Component
public class AuditLogMapper {

    public AuditLog toEntity(CreateAuditLogRequest request) {
        AuditLog log = new AuditLog();
        log.setActorId(request.actorId());
        log.setActorEmail(request.actorEmail());
        log.setActorType(request.actorType());
        log.setAction(request.action());
        log.setResourceType(request.resourceType());
        log.setResourceId(request.resourceId());
        log.setBeforeData(request.beforeData());
        log.setAfterData(request.afterData());
        log.setIpAddress(request.ipAddress());
        log.setUserAgent(request.userAgent());
        return log;
    }

    public AuditLogResponse toResponse(AuditLog log) {
        return new AuditLogResponse(
                log.getId(),
                log.getActorId(),
                log.getActorEmail(),
                log.getActorType(),
                log.getAction(),
                log.getResourceType(),
                log.getResourceId(),
                log.getBeforeData(),
                log.getAfterData(),
                log.getIpAddress(),
                log.getUserAgent(),
                log.getCreatedAt(),
                log.getUpdatedAt()
        );
    }
}
