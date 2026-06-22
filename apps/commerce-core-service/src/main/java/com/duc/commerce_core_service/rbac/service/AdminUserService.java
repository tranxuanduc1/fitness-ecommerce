package com.duc.commerce_core_service.rbac.service;

import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.rbac.entity.AdminUser;
import com.duc.commerce_core_service.rbac.entity.Role;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import com.duc.commerce_core_service.rbac.repository.AdminUserRepository;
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
public class AdminUserService {

    private final AdminUserRepository repository;
    private final RoleService roleService;

    public AdminUserService(AdminUserRepository repository, RoleService roleService) {
        this.repository = repository;
        this.roleService = roleService;
    }

    @Transactional
    public AdminUser create(String email, String fullName, String passwordHash, Set<UUID> roleIds) {
        if (repository.existsByEmailIgnoreCaseAndDeletedAtIsNull(email)) {
            throw new BusinessException(ErrorCode.ADMIN_USER_ALREADY_EXISTS, "Admin email already exists: " + email);
        }

        AdminUser user = new AdminUser();
        user.setEmail(email);
        user.setFullName(fullName);
        user.setPasswordHash(passwordHash);
        user.setStatus(AdminUserStatus.ACTIVE);
        if (roleIds != null) {
            roleIds.forEach(roleId -> user.getRoles().add(roleService.findActiveById(roleId)));
        }
        return repository.save(user);
    }

    @Transactional(readOnly = true)
    public AdminUser getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public AdminUser getByEmail(String email) {
        return repository.findByEmailIgnoreCaseAndDeletedAtIsNull(email)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ADMIN_USER_NOT_FOUND,
                        "Admin user not found with email: " + email
                ));
    }

    @Transactional(readOnly = true)
    public Page<AdminUser> search(String keyword, AdminUserStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (status != null) {
            return repository.findByStatusAndDeletedAtIsNull(status, pageable);
        }

        if (keyword != null && !keyword.isBlank()) {
            return repository.findByFullNameContainingIgnoreCaseAndDeletedAtIsNull(keyword, pageable);
        }

        return repository.findByDeletedAtIsNull(pageable);
    }

    @Transactional
    public AdminUser assignRole(UUID adminUserId, UUID roleId) {
        AdminUser user = findActiveById(adminUserId);
        Role role = roleService.findActiveById(roleId);
        user.getRoles().add(role);
        return repository.save(user);
    }

    @Transactional
    public AdminUser removeRole(UUID adminUserId, UUID roleId) {
        AdminUser user = findActiveById(adminUserId);
        user.getRoles().removeIf(role -> role.getId().equals(roleId));
        return repository.save(user);
    }

    @Transactional
    public AdminUser updateStatus(UUID id, AdminUserStatus status) {
        AdminUser user = findActiveById(id);
        user.setStatus(status);
        return repository.save(user);
    }

    @Transactional
    public void delete(UUID id) {
        AdminUser user = findActiveById(id);
        user.setDeletedAt(OffsetDateTime.now());
        repository.save(user);
    }

    private AdminUser findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ADMIN_USER_NOT_FOUND,
                        "Admin user not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
