package com.duc.commerce_core_service.audit.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.entity.AuditLog;
import com.duc.commerce_core_service.audit.enums.AuditActorType;
import com.duc.commerce_core_service.audit.dto.request.AuditLogSearchRequest;
import com.duc.commerce_core_service.audit.dto.request.CreateAuditLogRequest;
import com.duc.commerce_core_service.audit.dto.response.AuditLogResponse;
import com.duc.commerce_core_service.audit.mapper.AuditLogMapper;
import com.duc.commerce_core_service.audit.repository.AuditLogRepository;
import com.duc.commerce_core_service.auth.security.AuthenticatedUser;
import com.duc.commerce_core_service.auth.security.SecurityUtils;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.UUID;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;
    private final AuditLogMapper mapper;
    private final PaginationHelper paginationHelper;
    private final ObjectMapper objectMapper;

    public AuditLogService(
            AuditLogRepository repository,
            AuditLogMapper mapper,
            PaginationHelper paginationHelper,
            ObjectMapper objectMapper
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AuditLogResponse record(CreateAuditLogRequest request) {
        return mapper.toResponse(repository.save(mapper.toEntity(request)));
    }

    @Transactional
    public AuditLog record(
            UUID actorId,
            String actorEmail,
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
        log.setActorEmail(actorEmail);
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

    @Transactional
    public AuditLog recordAdminAction(
            String action,
            String resourceType,
            UUID resourceId,
            Object beforeData,
            Object afterData
    ) {
        AuditMetadata metadata = AuditMetadata.fromCurrentRequest();
        return record(
                metadata.actorId(),
                metadata.actorEmail(),
                metadata.actorType(),
                action,
                resourceType,
                resourceId,
                toMap(beforeData),
                toMap(afterData),
                metadata.ipAddress(),
                metadata.userAgent()
        );
    }

    private Map<String, Object> toMap(Object value) {
        if (value == null) {
            return null;
        }
        return objectMapper.convertValue(value, new TypeReference<>() {
        });
    }

    public static class AuditMetadata {
        private final UUID actorId;
        private final String actorEmail;
        private final AuditActorType actorType;
        private final String ipAddress;
        private final String userAgent;

        public AuditMetadata(
                UUID actorId,
                String actorEmail,
                AuditActorType actorType,
                String ipAddress,
                String userAgent
        ) {
            this.actorId = actorId;
            this.actorEmail = actorEmail;
            this.actorType = actorType;
            this.ipAddress = ipAddress;
            this.userAgent = userAgent;
        }

        public static AuditMetadata fromCurrentRequest() {
            AuthenticatedUser user = SecurityUtils.currentUserOrNull();
            AuditActorType actorType = user == null
                    ? AuditActorType.SYSTEM
                    : (user.subjectType() == com.duc.commerce_core_service.auth.enums.AuthenticatedSubjectType.ADMIN
                    ? AuditActorType.ADMIN
                    : AuditActorType.CUSTOMER);
            HttpServletRequest request = currentRequest();
            return new AuditMetadata(
                    user == null ? null : user.subjectId(),
                    user == null ? null : user.email(),
                    actorType,
                    request == null ? null : firstNonBlank(request.getHeader("X-Forwarded-For"), request.getRemoteAddr()),
                    request == null ? null : request.getHeader("User-Agent")
            );
        }

        private static HttpServletRequest currentRequest() {
            RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
            if (attributes instanceof ServletRequestAttributes servletRequestAttributes) {
                return servletRequestAttributes.getRequest();
            }
            return null;
        }

        private static String firstNonBlank(String first, String fallback) {
            if (first != null && !first.isBlank()) {
                return first.split(",")[0].trim();
            }
            return fallback;
        }

        public UUID actorId() {
            return actorId;
        }

        public String actorEmail() {
            return actorEmail;
        }

        public AuditActorType actorType() {
            return actorType;
        }

        public String ipAddress() {
            return ipAddress;
        }

        public String userAgent() {
            return userAgent;
        }
    }

}
