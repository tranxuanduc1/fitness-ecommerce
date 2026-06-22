package com.duc.commerce_core_service.audit.service;

import com.duc.commerce_core_service.audit.entity.AuditLog;
import com.duc.commerce_core_service.audit.enums.AuditActorType;
import com.duc.commerce_core_service.audit.repository.AuditLogRepository;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;

    public AuditLogService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public AuditLog record(
            UUID actorId,
            AuditActorType actorType,
            String action,
            String resourceType,
            UUID resourceId,
            Map<String, Object> beforeData,
            Map<String, Object> afterData,
            String ipAddress,
            String userAgent
    ) {
        AuditLog log = new AuditLog();
        log.setActorId(actorId);
        log.setActorType(actorType);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setBeforeData(beforeData);
        log.setAfterData(afterData);
        log.setIpAddress(ipAddress);
        log.setUserAgent(userAgent);
        return repository.save(log);
    }

    @Transactional(readOnly = true)
    public AuditLog getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.AUDIT_LOG_NOT_FOUND,
                        "Audit log not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public Page<AuditLog> search(
            UUID actorId,
            AuditActorType actorType,
            String action,
            String resourceType,
            UUID resourceId,
            Integer page,
            Integer pageSize
    ) {
        Pageable pageable = pageable(page, pageSize);

        if (actorId != null) {
            return repository.findByActorId(actorId, pageable);
        }

        if (actorType != null) {
            return repository.findByActorType(actorType, pageable);
        }

        if (action != null && !action.isBlank()) {
            return repository.findByAction(action, pageable);
        }

        if (resourceType != null && resourceId != null) {
            return repository.findByResourceTypeAndResourceId(resourceType, resourceId, pageable);
        }

        if (resourceType != null && !resourceType.isBlank()) {
            return repository.findByResourceType(resourceType, pageable);
        }

        return repository.findAll(pageable);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
