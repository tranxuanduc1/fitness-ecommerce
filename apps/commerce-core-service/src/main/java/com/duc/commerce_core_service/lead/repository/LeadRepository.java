package com.duc.commerce_core_service.lead.repository;

import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID> {

    Page<Lead> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Lead> findByStatus(LeadStatus status, Pageable pageable);

    Page<Lead> findByPhone(String phone, Pageable pageable);

    Page<Lead> findByEmailIgnoreCase(String email, Pageable pageable);

    Page<Lead> findByProductCode(String productCode, Pageable pageable);

    long countByPhoneAndCreatedAtAfter(String phone, java.time.OffsetDateTime createdAt);

    @Query("""
            SELECT l
            FROM Lead l
            WHERE (:customerId IS NULL OR l.customer.id = :customerId)
              AND (:status IS NULL OR l.status = :status)
              AND (:phone IS NULL OR :phone = '' OR l.phone = :phone)
              AND (:email IS NULL OR :email = '' OR LOWER(l.email) = LOWER(:email))
              AND (:productCode IS NULL OR :productCode = '' OR l.productCode = :productCode)
            """)
    Page<Lead> search(
            @Param("customerId") UUID customerId,
            @Param("status") LeadStatus status,
            @Param("phone") String phone,
            @Param("email") String email,
            @Param("productCode") String productCode,
            Pageable pageable
    );
}
