package com.duc.commerce_core_service.customer.repository;

import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, UUID> {

    Optional<CustomerAddress> findByIdAndDeletedAtIsNull(UUID id);

    Page<CustomerAddress> findByDeletedAtIsNull(Pageable pageable);

    List<CustomerAddress> findByCustomerIdAndDeletedAtIsNull(UUID customerId);

    List<CustomerAddress> findByCustomerIdAndDeletedAtIsNullOrderByCreatedAtAsc(UUID customerId);

    Page<CustomerAddress> findByCustomerIdAndDeletedAtIsNull(UUID customerId, Pageable pageable);

    Optional<CustomerAddress> findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(UUID customerId);

    Page<CustomerAddress> findByReceiverPhoneAndDeletedAtIsNull(String receiverPhone, Pageable pageable);

    @Query("""
            SELECT a
            FROM CustomerAddress a
            WHERE a.deletedAt IS NULL
              AND (:customerId IS NULL OR a.customer.id = :customerId)
              AND (
                    :receiverPhone IS NULL OR :receiverPhone = ''
                    OR a.receiverPhone = :receiverPhone
              )
            """)
    Page<CustomerAddress> search(
            @Param("customerId") UUID customerId,
            @Param("receiverPhone") String receiverPhone,
            Pageable pageable
    );
}
