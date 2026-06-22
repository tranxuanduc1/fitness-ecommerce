package com.duc.commerce_core_service.customer.service;

import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.request.CustomerAddressSearchRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerAddressResponse;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.entity.CustomerAddress;
import com.duc.commerce_core_service.customer.mapper.CustomerAddressMapper;
import com.duc.commerce_core_service.customer.repository.CustomerAddressRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class CustomerAddressService {

    private final CustomerAddressRepository repository;
    private final CustomerService customerService;
    private final CustomerAddressMapper mapper;

    public CustomerAddressService(CustomerAddressRepository repository, CustomerService customerService, CustomerAddressMapper mapper) {
        this.repository = repository;
        this.customerService = customerService;
        this.mapper = mapper;
    }

    @Transactional
    public CustomerAddressResponse create(CreateCustomerAddressRequest request) {
        Customer customer = customerService.findActiveById(request.customerId());
        CustomerAddress address = mapper.toEntity(request, customer);
        if (address.getDefaultAddress()) {
            clearDefaultAddress(request.customerId(), null);
        }
        return mapper.toResponse(repository.save(address));
    }

    @Transactional
    public CustomerAddress create(
            UUID customerId,
            String receiverName,
            String receiverPhone,
            String province,
            String district,
            String ward,
            String addressLine,
            boolean defaultAddress
    ) {
        Customer customer = customerService.findActiveById(customerId);
        CustomerAddress address = new CustomerAddress();
        address.setCustomer(customer);
        address.setReceiverName(receiverName);
        address.setReceiverPhone(receiverPhone);
        address.setProvince(province);
        address.setDistrict(district);
        address.setWard(ward);
        address.setAddressLine(addressLine);
        address.setDefaultAddress(defaultAddress);

        if (defaultAddress) {
            clearDefaultAddress(customerId, null);
        }

        return repository.save(address);
    }

    @Transactional(readOnly = true)
    public CustomerAddress getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public CustomerAddressResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> listResponseByCustomer(UUID customerId) {
        return listByCustomer(customerId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerAddress> listByCustomer(UUID customerId) {
        customerService.findActiveById(customerId);
        return repository.findByCustomerIdAndDeletedAtIsNull(customerId);
    }

    @Transactional(readOnly = true)
    public Page<CustomerAddress> search(UUID customerId, String receiverPhone, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        if (customerId != null) {
            return repository.findByCustomerIdAndDeletedAtIsNull(customerId, pageable);
        }

        if (receiverPhone != null && !receiverPhone.isBlank()) {
            return repository.findByReceiverPhoneAndDeletedAtIsNull(receiverPhone, pageable);
        }

        return repository.findByDeletedAtIsNull(pageable);
    }

    @Transactional(readOnly = true)
    public Page<CustomerAddressResponse> search(CustomerAddressSearchRequest request) {
        return search(request.customerId(), request.receiverPhone(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    @Transactional
    public CustomerAddressResponse update(UUID id, UpdateCustomerAddressRequest request) {
        CustomerAddress address = findActiveById(id);
        Customer customer = customerService.findActiveById(request.customerId());
        mapper.updateEntity(address, request, customer);
        if (address.getDefaultAddress()) {
            clearDefaultAddress(request.customerId(), id);
        }
        return mapper.toResponse(repository.save(address));
    }

    @Transactional
    public CustomerAddress setDefault(UUID id) {
        CustomerAddress address = findActiveById(id);
        UUID customerId = address.getCustomer().getId();
        clearDefaultAddress(customerId, id);
        address.setDefaultAddress(true);
        return repository.save(address);
    }

    @Transactional
    public CustomerAddressResponse setDefaultResponse(UUID id) {
        return mapper.toResponse(setDefault(id));
    }

    @Transactional
    public void delete(UUID id) {
        CustomerAddress address = findActiveById(id);
        address.setDeletedAt(OffsetDateTime.now());
        repository.save(address);
    }

    CustomerAddress findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CUSTOMER_ADDRESS_NOT_FOUND,
                        "Customer address not found with id: " + id
                ));
    }

    private void clearDefaultAddress(UUID customerId, UUID exceptAddressId) {
        repository.findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(customerId)
                .filter(address -> exceptAddressId == null || !address.getId().equals(exceptAddressId))
                .ifPresent(address -> {
                    address.setDefaultAddress(false);
                    repository.save(address);
                });
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        int safePage = page == null || page < 1 ? 0 : page - 1;
        int safeSize = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        return PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }
}
