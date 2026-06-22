package com.duc.commerce_core_service.audit.repository;

import com.duc.commerce_core_service.audit.entity.AuditLog;
import com.duc.commerce_core_service.audit.enums.AuditActorType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {

    Page<AuditLog> findByActorId(UUID actorId, Pageable pageable);

    Page<AuditLog> findByActorType(AuditActorType actorType, Pageable pageable);

    Page<AuditLog> findByAction(String action, Pageable pageable);

    Page<AuditLog> findByResourceType(String resourceType, Pageable pageable);

    Page<AuditLog> findByResourceTypeAndResourceId(String resourceType, UUID resourceId, Pageable pageable);

    @Query("""
            SELECT a
            FROM AuditLog a
            WHERE (:actorId IS NULL OR a.actorId = :actorId)
              AND (:actorType IS NULL OR a.actorType = :actorType)
              AND (:action IS NULL OR :action = '' OR a.action = :action)
              AND (:resourceType IS NULL OR :resourceType = '' OR a.resourceType = :resourceType)
              AND (:resourceId IS NULL OR a.resourceId = :resourceId)
            """)
    Page<AuditLog> search(
            @Param("actorId") UUID actorId,
            @Param("actorType") AuditActorType actorType,
            @Param("action") String action,
            @Param("resourceType") String resourceType,
            @Param("resourceId") UUID resourceId,
            Pageable pageable
    );
}
