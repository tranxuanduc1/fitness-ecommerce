package com.duc.commerce_core_service.rbac.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import com.duc.commerce_core_service.rbac.dto.request.AdminUserSearchRequest;
import com.duc.commerce_core_service.rbac.dto.request.CreateAdminUserRequest;
import com.duc.commerce_core_service.rbac.dto.response.AdminUserResponse;
import com.duc.commerce_core_service.rbac.entity.AdminUser;
import com.duc.commerce_core_service.rbac.entity.Role;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import com.duc.commerce_core_service.rbac.mapper.AdminUserMapper;
import com.duc.commerce_core_service.rbac.repository.AdminUserRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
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
public class AdminUserService {

    private final AdminUserRepository repository;
    private final RoleService roleService;
    private final AdminUserMapper mapper;
    private final PaginationHelper paginationHelper;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;

    public AdminUserService(
            AdminUserRepository repository,
            RoleService roleService,
            AdminUserMapper mapper,
            PaginationHelper paginationHelper,
            PasswordEncoder passwordEncoder,
            AuditLogService auditLogService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.roleService = roleService;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AdminUserResponse create(CreateAdminUserRequest request) {
        if (repository.existsByEmailIgnoreCaseAndDeletedAtIsNull(request.email())) {
            throw new BusinessException(ErrorCode.ADMIN_USER_ALREADY_EXISTS, "Admin email already exists: " + request.email());
        }

        Set<Role> roles = request.roleIds() == null
                ? Set.of()
                : request.roleIds().stream()
                        .map(roleService::findActiveById)
                        .collect(java.util.stream.Collectors.toSet());
        AdminUser user = mapper.toEntity(request, roles);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        AdminUser saved = repository.save(user);
        auditLogService.recordAdminAction("ADMIN_USER_CREATED", "AdminUser", saved.getId(), null, snapshot(saved));
        return mapper.toResponse(saved);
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
    public AdminUserResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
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
    public AdminUserResponse getResponseByEmail(String email) {
        return mapper.toResponse(getByEmail(email));
    }

    @Transactional(readOnly = true)
    public AdminUser getActiveByEmailForAuth(String email) {
        AdminUser user = getByEmail(email);
        if (user.getStatus() != AdminUserStatus.ACTIVE) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Admin user is not active");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public AdminUser getActiveByIdForAuth(UUID id) {
        AdminUser user = findActiveById(id);
        if (user.getStatus() != AdminUserStatus.ACTIVE) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Admin user is not active");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public Page<AdminUser> search(String keyword, AdminUserStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(normalize(keyword), status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> search(AdminUserSearchRequest request) {
        return search(request.keyword(), request.status(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional
    public AdminUser assignRole(UUID adminUserId, UUID roleId) {
        AdminUser user = findActiveById(adminUserId);
        Map<String, Object> before = snapshot(user);
        Role role = roleService.findActiveById(roleId);
        user.getRoles().add(role);
        AdminUser saved = repository.save(user);
        auditLogService.recordAdminAction("ADMIN_USER_UPDATED", "AdminUser", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public AdminUserResponse assignRoleResponse(UUID adminUserId, UUID roleId) {
        return mapper.toResponse(assignRole(adminUserId, roleId));
    }

    @Transactional
    public AdminUser removeRole(UUID adminUserId, UUID roleId) {
        AdminUser user = findActiveById(adminUserId);
        Map<String, Object> before = snapshot(user);
        user.getRoles().removeIf(role -> role.getId().equals(roleId));
        AdminUser saved = repository.save(user);
        auditLogService.recordAdminAction("ADMIN_USER_UPDATED", "AdminUser", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public AdminUserResponse removeRoleResponse(UUID adminUserId, UUID roleId) {
        return mapper.toResponse(removeRole(adminUserId, roleId));
    }

    @Transactional
    public AdminUser updateStatus(UUID id, AdminUserStatus status) {
        AdminUser user = findActiveById(id);
        Map<String, Object> before = snapshot(user);
        transitionStatus(user, status);
        AdminUser saved = repository.save(user);
        auditLogService.recordAdminAction("ADMIN_USER_UPDATED", "AdminUser", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public AdminUserResponse updateStatusResponse(UUID id, AdminUserStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public void delete(UUID id) {
        AdminUser user = findActiveById(id);
        Map<String, Object> before = snapshot(user);
        user.setDeletedAt(OffsetDateTime.now());
        repository.save(user);
        auditLogService.recordAdminAction("ADMIN_USER_DELETED", "AdminUser", user.getId(), before, snapshot(user));
    }

    private AdminUser findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.ADMIN_USER_NOT_FOUND,
                        "Admin user not found with id: " + id
                ));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void transitionStatus(AdminUser user, AdminUserStatus target) {
        user.getStatus().ensureCanTransitionTo(target, "admin user " + user.getId());
        user.setStatus(target);
    }

    private Map<String, Object> snapshot(AdminUser user) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("email", user.getEmail());
        data.put("fullName", user.getFullName());
        data.put("status", user.getStatus());
        data.put("roleCodes", user.getRoles().stream().map(Role::getRoleCode).sorted().toList());
        data.put("deletedAt", user.getDeletedAt());
        return data;
    }

}
