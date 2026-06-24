package com.duc.commerce_core_service.rbac.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.rbac.dto.request.CreatePermissionRequest;
import com.duc.commerce_core_service.rbac.dto.request.PermissionSearchRequest;
import com.duc.commerce_core_service.rbac.dto.response.PermissionResponse;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.mapper.PermissionMapper;
import com.duc.commerce_core_service.rbac.repository.PermissionRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class PermissionService {

    private final PermissionRepository repository;
    private final PermissionMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;

    public PermissionService(PermissionRepository repository, PermissionMapper mapper, PaginationHelper paginationHelper, AuditLogService auditLogService) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public PermissionResponse create(CreatePermissionRequest request) {
        if (repository.existsByPermissionCodeAndDeletedAtIsNull(request.permissionCode())) {
            throw new BusinessException(ErrorCode.PERMISSION_ALREADY_EXISTS, "Permission code already exists: " + request.permissionCode());
        }

        Permission saved = repository.save(mapper.toEntity(request));
        auditLogService.recordAdminAction("PERMISSION_CREATED", "Permission", saved.getId(), null, snapshot(saved));
        return mapper.toResponse(saved);
    }

    @Transactional
    public Permission create(String permissionCode, String name, String description) {
        if (repository.existsByPermissionCodeAndDeletedAtIsNull(permissionCode)) {
            throw new BusinessException(ErrorCode.PERMISSION_ALREADY_EXISTS, "Permission code already exists: " + permissionCode);
        }

        Permission permission = new Permission();
        permission.setPermissionCode(permissionCode);
        permission.setName(name);
        permission.setDescription(description);
        return repository.save(permission);
    }

    @Transactional(readOnly = true)
    public Permission getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public PermissionResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Permission getByCode(String permissionCode) {
        return repository.findByPermissionCodeAndDeletedAtIsNull(permissionCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PERMISSION_NOT_FOUND,
                        "Permission not found with code: " + permissionCode
                ));
    }

    @Transactional(readOnly = true)
    public PermissionResponse getResponseByCode(String permissionCode) {
        return mapper.toResponse(getByCode(permissionCode));
    }

    @Transactional(readOnly = true)
    public Page<Permission> search(String keyword, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return repository.search(normalize(keyword), pageable);
    }

    @Transactional(readOnly = true)
    public Page<PermissionResponse> search(PermissionSearchRequest request) {
        return search(request.keyword(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public void delete(UUID id) {
        Permission permission = findActiveById(id);
        Map<String, Object> before = snapshot(permission);
        permission.setDeletedAt(OffsetDateTime.now());
        repository.save(permission);
        auditLogService.recordAdminAction("PERMISSION_DELETED", "Permission", permission.getId(), before, snapshot(permission));
    }

    Permission findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PERMISSION_NOT_FOUND,
                        "Permission not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Map<String, Object> snapshot(Permission permission) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", permission.getId());
        data.put("permissionCode", permission.getPermissionCode());
        data.put("name", permission.getName());
        data.put("description", permission.getDescription());
        data.put("deletedAt", permission.getDeletedAt());
        return data;
    }

}
