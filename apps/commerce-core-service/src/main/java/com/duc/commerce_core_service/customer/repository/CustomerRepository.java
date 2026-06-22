package com.duc.commerce_core_service.customer.repository;

import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Customer> findByPhoneAndDeletedAtIsNull(String phone);

    Optional<Customer> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    boolean existsByPhoneAndDeletedAtIsNull(String phone);

    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    Page<Customer> findByDeletedAtIsNull(Pageable pageable);

    Page<Customer> findByStatusAndDeletedAtIsNull(CustomerStatus status, Pageable pageable);

    Page<Customer> findByFullNameContainingIgnoreCaseAndDeletedAtIsNull(String fullName, Pageable pageable);
}
