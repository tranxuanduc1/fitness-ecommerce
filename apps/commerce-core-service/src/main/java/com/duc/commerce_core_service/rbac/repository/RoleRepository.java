package com.duc.commerce_core_service.rbac.repository;

import com.duc.commerce_core_service.rbac.entity.Role;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface RoleRepository extends JpaRepository<Role, UUID> {

    Optional<Role> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Role> findByRoleCodeAndDeletedAtIsNull(String roleCode);

    boolean existsByRoleCodeAndDeletedAtIsNull(String roleCode);

    Page<Role> findByDeletedAtIsNull(Pageable pageable);

    Page<Role> findByNameContainingIgnoreCaseAndDeletedAtIsNull(String name, Pageable pageable);

    @Query("""
            SELECT r
            FROM Role r
            WHERE r.deletedAt IS NULL
              AND (
                    :keyword IS NULL OR :keyword = ''
                    OR LOWER(r.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Role> search(@Param("keyword") String keyword, Pageable pageable);
}
