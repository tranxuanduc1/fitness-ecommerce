package com.duc.commerce_core_service.customer.repository;

import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CustomerAddressRepository extends JpaRepository<CustomerAddress, UUID> {

    Optional<CustomerAddress> findByIdAndDeletedAtIsNull(UUID id);

    Page<CustomerAddress> findByDeletedAtIsNull(Pageable pageable);

    List<CustomerAddress> findByCustomerIdAndDeletedAtIsNull(UUID customerId);

    Page<CustomerAddress> findByCustomerIdAndDeletedAtIsNull(UUID customerId, Pageable pageable);

    Optional<CustomerAddress> findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(UUID customerId);

    Page<CustomerAddress> findByReceiverPhoneAndDeletedAtIsNull(String receiverPhone, Pageable pageable);
}
