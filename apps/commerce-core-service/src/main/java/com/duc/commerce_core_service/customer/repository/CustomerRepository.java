package com.duc.commerce_core_service.customer.repository;

import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Customer> findByPhoneAndDeletedAtIsNull(String phone);

    Optional<Customer> findByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    @Query("""
            SELECT c
            FROM Customer c
            WHERE c.deletedAt IS NULL
              AND (
                    LOWER(c.email) = LOWER(:identifier)
                    OR c.phone = :identifier
              )
            """)
    Optional<Customer> findByEmailOrPhoneForAuth(@Param("identifier") String identifier);

    boolean existsByPhoneAndDeletedAtIsNull(String phone);

    boolean existsByEmailIgnoreCaseAndDeletedAtIsNull(String email);

    Page<Customer> findByDeletedAtIsNull(Pageable pageable);

    Page<Customer> findByStatusAndDeletedAtIsNull(CustomerStatus status, Pageable pageable);

    Page<Customer> findByFullNameContainingIgnoreCaseAndDeletedAtIsNull(String fullName, Pageable pageable);

    @Query("""
            SELECT c
            FROM Customer c
            WHERE c.deletedAt IS NULL
              AND (:status IS NULL OR c.status = :status)
              AND (
                    :keyword IS NULL OR :keyword = ''
                    OR LOWER(c.fullName) LIKE LOWER(CONCAT('%', :keyword, '%'))
              )
            """)
    Page<Customer> search(
            @Param("keyword") String keyword,
            @Param("status") CustomerStatus status,
            Pageable pageable
    );
}
