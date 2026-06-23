package com.duc.commerce_core_service.audit.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.entity.AuditLog;
import com.duc.commerce_core_service.audit.enums.AuditActorType;
import com.duc.commerce_core_service.audit.dto.request.AuditLogSearchRequest;
import com.duc.commerce_core_service.audit.dto.request.CreateAuditLogRequest;
import com.duc.commerce_core_service.audit.dto.response.AuditLogResponse;
import com.duc.commerce_core_service.audit.mapper.AuditLogMapper;
import com.duc.commerce_core_service.audit.repository.AuditLogRepository;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;
    private final PaginationHelper paginationHelper;

    public AuditLogService(AuditLogRepository repository, AuditLogMapper mapper, PaginationHelper paginationHelper) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.mapper = mapper;
    }

    @Transactional
    public AuditLogResponse record(CreateAuditLogRequest request) {
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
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
    public AuditLogResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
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

        return repository.search(
                actorId,
                actorType,
                normalize(action),
                normalize(resourceType),
                resourceId,
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(AuditLogSearchRequest request) {
        return search(
                request.actorId(),
                request.actorType(),
                request.action(),
                request.resourceType(),
                request.resourceId(),
                request.page(),
                request.pageSize()
        ).map(mapper::toResponse);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

}
