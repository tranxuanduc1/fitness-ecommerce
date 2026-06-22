package com.duc.commerce_core_service.rbac.repository;

import com.duc.commerce_core_service.rbac.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Role> findByRoleCodeAndDeletedAtIsNull(String roleCode);

    boolean existsByRoleCodeAndDeletedAtIsNull(String roleCode);

    Page<Role> findByDeletedAtIsNull(Pageable pageable);

    Page<Role> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);
}
