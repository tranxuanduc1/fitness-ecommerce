package com.duc.commerce_core_service.rbac.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.rbac.dto.request.CreateRoleRequest;
import com.duc.commerce_core_service.rbac.dto.request.RoleSearchRequest;
import com.duc.commerce_core_service.rbac.dto.response.RoleResponse;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.entity.Role;
import com.duc.commerce_core_service.rbac.mapper.RoleMapper;
import com.duc.commerce_core_service.rbac.repository.RoleRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class RoleService {

    private final RoleRepository repository;
    private final PermissionService permissionService;
    private final RoleMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;

    public RoleService(RoleRepository repository, PermissionService permissionService, RoleMapper mapper, PaginationHelper paginationHelper, AuditLogService auditLogService) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.permissionService = permissionService;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public RoleResponse create(CreateRoleRequest request) {
        if (repository.existsByRoleCodeAndDeletedAtIsNull(request.roleCode())) {
            throw new BusinessException(ErrorCode.ROLE_ALREADY_EXISTS, "Role code already exists: " + request.roleCode());
        }

        Set<Permission> permissions = request.permissionIds() == null
                ? Set.of()
                : request.permissionIds().stream()
                        .map(permissionService::findActiveById)
                        .collect(java.util.stream.Collectors.toSet());
        Role saved = repository.save(mapper.toEntity(request, permissions));
        auditLogService.recordAdminAction("ROLE_CREATED", "Role", saved.getId(), null, snapshot(saved));
        return mapper.toResponse(saved);
    }

    @Transactional
    public Role create(String roleCode, String name, String description, Set<UUID> permissionIds) {
        if (repository.existsByRoleCodeAndDeletedAtIsNull(roleCode)) {
            throw new BusinessException(ErrorCode.ROLE_ALREADY_EXISTS, "Role code already exists: " + roleCode);
        }

        Role role = new Role();
        role.setRoleCode(roleCode);
        role.setName(name);
        role.setDescription(description);
        if (permissionIds != null) {
            permissionIds.forEach(permissionId -> role.getPermissions().add(permissionService.findActiveById(permissionId)));
        }
        return repository.save(role);
    }

    @Transactional(readOnly = true)
    public Role getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public RoleResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Role getByCode(String roleCode) {
        return repository.findByRoleCodeAndDeletedAtIsNull(roleCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ROLE_NOT_FOUND,
                        "Role not found with code: " + roleCode
                ));
    }

    @Transactional(readOnly = true)
    public RoleResponse getResponseByCode(String roleCode) {
        return mapper.toResponse(getByCode(roleCode));
    }

    @Transactional(readOnly = true)
    public Page<Role> search(String keyword, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return repository.search(normalize(keyword), pageable);
    }

    @Transactional(readOnly = true)
    public Page<RoleResponse> search(RoleSearchRequest request) {
        return search(request.keyword(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public Role assignPermission(UUID roleId, UUID permissionId) {
        Role role = findActiveById(roleId);
        Map<String, Object> before = snapshot(role);
        Permission permission = permissionService.findActiveById(permissionId);
        role.getPermissions().add(permission);
        Role saved = repository.save(role);
        auditLogService.recordAdminAction("ROLE_UPDATED", "Role", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public RoleResponse assignPermissionResponse(UUID roleId, UUID permissionId) {
        return mapper.toResponse(assignPermission(roleId, permissionId));
    }

    @Transactional
    public Role removePermission(UUID roleId, UUID permissionId) {
        Role role = findActiveById(roleId);
        Map<String, Object> before = snapshot(role);
        role.getPermissions().removeIf(permission -> permission.getId().equals(permissionId));
        Role saved = repository.save(role);
        auditLogService.recordAdminAction("ROLE_UPDATED", "Role", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public RoleResponse removePermissionResponse(UUID roleId, UUID permissionId) {
        return mapper.toResponse(removePermission(roleId, permissionId));
    }

    @Transactional
    public void delete(UUID id) {
        Role role = findActiveById(id);
        Map<String, Object> before = snapshot(role);
        role.setDeletedAt(OffsetDateTime.now());
        repository.save(role);
        auditLogService.recordAdminAction("ROLE_DELETED", "Role", role.getId(), before, snapshot(role));
    }

    Role findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ROLE_NOT_FOUND,
                        "Role not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Map<String, Object> snapshot(Role role) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", role.getId());
        data.put("roleCode", role.getRoleCode());
        data.put("name", role.getName());
        data.put("description", role.getDescription());
        data.put("permissionCodes", role.getPermissions().stream().map(Permission::getPermissionCode).sorted().toList());
        data.put("deletedAt", role.getDeletedAt());
        return data;
    }

}
