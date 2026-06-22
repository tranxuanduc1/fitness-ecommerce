package com.duc.commerce_core_service.rbac.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.rbac.entity.Permission;
import com.duc.commerce_core_service.rbac.repository.PermissionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class PermissionService {

    private final PermissionRepository repository;

    public PermissionService(PermissionRepository repository) {
        this.repository = repository;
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
    public Permission getByCode(String permissionCode) {
        return repository.findByPermissionCodeAndDeletedAtIsNull(permissionCode)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PERMISSION_NOT_FOUND,
                        "Permission not found with code: " + permissionCode
                ));
    }

    @Transactional(readOnly = true)
    public Page<Permission> search(String keyword, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);
        return keyword == null || keyword.isBlank()
                ? repository.findByDeletedAtIsNull(pageable)
                : repository.findByNameContainingIgnoreCaseAndDeletedAtIsNull(keyword, pageable);
    }

    @Transactional
    public void delete(UUID id) {
        Permission permission = findActiveById(id);
        permission.setDeletedAt(OffsetDateTime.now());
        repository.save(permission);
    }

    Permission findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.PERMISSION_NOT_FOUND,
                        "Permission not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
