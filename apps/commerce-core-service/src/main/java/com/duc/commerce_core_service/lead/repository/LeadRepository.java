package com.duc.commerce_core_service.lead.repository;

import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface LeadRepository extends JpaRepository<Lead, UUID> {

    Page<Lead> findByCustomerId(UUID customerId, Pageable pageable);

    Page<Lead> findByStatus(LeadStatus status, Pageable pageable);

    Page<Lead> findByPhone(String phone, Pageable pageable);

    Page<Lead> findByEmailIgnoreCase(String email, Pageable pageable);

    Page<Lead> findByProductCode(String productCode, Pageable pageable);
}
