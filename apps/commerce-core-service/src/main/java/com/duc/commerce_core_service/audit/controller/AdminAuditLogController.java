package com.duc.commerce_core_service.audit.controller;

import com.duc.commerce_core_service.audit.dto.request.AuditLogSearchRequest;
import com.duc.commerce_core_service.audit.dto.response.AuditLogResponse;
import com.duc.commerce_core_service.audit.enums.AuditActorType;
import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/commerce/audit-logs")
public class AdminAuditLogController {

    private final AuditLogService service;

    public AdminAuditLogController(AuditLogService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('AUDIT_LOG_READ')")
    public ApiResponse<AuditLogResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('AUDIT_LOG_READ')")
    public ApiResponse<PageResponse<AuditLogResponse>> search(
            @RequestParam(required = false) UUID actorId,
            @RequestParam(required = false) AuditActorType actorType,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) UUID resourceId,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<AuditLogResponse> result = service.search(new AuditLogSearchRequest(
                actorId, actorType, action, resourceType, resourceId, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }
}
