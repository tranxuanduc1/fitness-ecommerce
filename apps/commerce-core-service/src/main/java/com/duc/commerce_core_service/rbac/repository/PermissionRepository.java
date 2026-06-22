package com.duc.commerce_core_service.rbac.repository;

import com.duc.commerce_core_service.rbac.entity.Permission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PermissionRepository extends JpaRepository<Permission, UUID> {

    Optional<Permission> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Permission> findByPermissionCodeAndDeletedAtIsNull(String permissionCode);

    boolean existsByPermissionCodeAndDeletedAtIsNull(String permissionCode);

    Page<Permission> findByDeletedAtIsNull(Pageable pageable);

    Page<Permission> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);

    @Query("""
            SELECT p
            FROM Permission p
            WHERE p.deletedAt IS NULL
              AND (
                    :keyword IS NULL OR :keyword = ''
                    OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Permission> search(@Param("keyword") String keyword, Pageable pageable);
}
