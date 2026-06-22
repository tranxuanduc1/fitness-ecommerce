package com.duc.commerce_core_service.rbac.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.entity.Role;
import com.duc.commerce_core_service.rbac.repository.RoleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Set;
import java.util.UUID;

@Service
public class RoleService {

    private final RoleRepository repository;
    private final PermissionService permissionService;

    public RoleService(RoleRepository repository, PermissionService permissionService) {
        this.repository = repository;
        this.permissionService = permissionService;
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
    public Role getByCode(String roleCode) {
        return repository.findByRoleCodeAndDeletedAtIsNull(roleCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ROLE_NOT_FOUND,
                        "Role not found with code: " + roleCode
                ));
    }

    @Transactional(readOnly = true)
    public Page<Role> search(String keyword, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return keyword == null || keyword.isBlank()
                ? repository.findByDeletedAtIsNull(pageable)
                : repository.findByNameContainingIgnoreCaseAndDeletedAtIsNull(keyword, pageable);
    }

    @Transactional
    public Role assignPermission(UUID roleId, UUID permissionId) {
        Role role = findActiveById(roleId);
        Permission permission = permissionService.findActiveById(permissionId);
        role.getPermissions().add(permission);
        return repository.save(role);
    }

    @Transactional
    public Role removePermission(UUID roleId, UUID permissionId) {
        Role role = findActiveById(roleId);
        role.getPermissions().removeIf(permission -> permission.getId().equals(permissionId));
        return repository.save(role);
    }

    @Transactional
    public void delete(UUID id) {
        Role role = findActiveById(id);
        role.setDeletedAt(OffsetDateTime.now());
        repository.save(role);
    }

    Role findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ROLE_NOT_FOUND,
                        "Role not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
