package com.duc.commerce_core_service.rbac.repository;

import com.duc.commerce_core_service.rbac.entity.AdminUser;
import com.duc.commerce_core_service.rbac.enums.AdminUserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {

    Optional<AdminUser> findByIdAndDeletedAtIsNull(UUID id);

    Optional<AdminUser> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    Page<AdminUser> findByDeletedAtIsNull(Pageable pageable);

    Page<AdminUser> findByStatusAndDeletedAtIsNull(AdminUserStatus status, Pageable pageable);

    Page<AdminUser> findByFullNameContainingIgnoreCaseAndDeletedAtIsNull(String fullName, Pageable pageable);
}
