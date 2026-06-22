package com.duc.commerce_core_service.rbac.repository;

import com.duc.commerce_core_service.rbac.entity.Permission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Permission> findByPermissionCodeAndDeletedAtIsNull(String permissionCode);

    boolean existsByPermissionCodeAndDeletedAtIsNull(String permissionCode);

    Page<Permission> findByDeletedAtIsNull(Pageable pageable);

    Page<Permission> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);
}
