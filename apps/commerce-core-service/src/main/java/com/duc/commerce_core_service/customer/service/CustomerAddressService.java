package com.duc.commerce_core_service.customer.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.common.contact.ContactNormalizationService;
import com.duc.commerce_core_service.common.contact.PhoneValidationService;
import com.duc.commerce_core_service.common.exception.BusinessException;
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
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.data.domain.Page;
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
    private final PaginationHelper paginationHelper;
    private final ContactNormalizationService contactNormalizationService;
    private final PhoneValidationService phoneValidationService;

    public CustomerAddressService(
            CustomerAddressRepository repository,
            CustomerService customerService,
            CustomerAddressMapper mapper,
            PaginationHelper paginationHelper,
            ContactNormalizationService contactNormalizationService,
            PhoneValidationService phoneValidationService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.customerService = customerService;
        this.mapper = mapper;
        this.contactNormalizationService = contactNormalizationService;
        this.phoneValidationService = phoneValidationService;
    }

    @Transactional
    public CustomerAddressResponse create(CreateCustomerAddressRequest request) {
        Customer customer = customerService.findActiveById(request.customerId());
        CustomerAddress address = mapper.toEntity(request, customer);
        normalizeAddress(address);
        boolean isFirstAddress = repository.findByCustomerIdAndDeletedAtIsNull(request.customerId()).isEmpty();
        if (isFirstAddress) {
            address.setDefaultAddress(true);
        }
        if (Boolean.TRUE.equals(address.getDefaultAddress())) {
            clearDefaultAddress(request.customerId(), null);
        }
        return mapper.toResponse(repository.save(address));
    }

    @Transactional
    public CustomerAddressResponse createCustomerAddress(CreateCustomerAddressRequest request) {
        return create(request);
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
        address.setReceiverPhone(contactNormalizationService.normalizePhone(receiverPhone));
        address.setDefaultAddress(defaultAddress);

        boolean isFirstAddress = repository.findByCustomerIdAndDeletedAtIsNull(customerId).isEmpty();
        if (isFirstAddress) {
            address.setDefaultAddress(true);
        }

        if (Boolean.TRUE.equals(address.getDefaultAddress())) {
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
    public CustomerAddressResponse getCustomerAddressResponseById(UUID id) {
        return getResponseById(id);
    }

    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> listResponseByCustomer(UUID customerId) {
        return listByCustomer(customerId).stream().map(mapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CustomerAddressResponse> listCustomerAddressResponses(UUID customerId) {
        return listResponseByCustomer(customerId);
    }

    @Transactional(readOnly = true)
    public List<CustomerAddress> listByCustomer(UUID customerId) {
        customerService.findActiveById(customerId);
        return repository.findByCustomerIdAndDeletedAtIsNull(customerId);
    }

    @Transactional(readOnly = true)
    public Page<CustomerAddress> search(UUID customerId, String receiverPhone, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(customerId, normalize(receiverPhone), pageable);
    }

    @Transactional(readOnly = true)
    public Page<CustomerAddressResponse> search(CustomerAddressSearchRequest request) {
        return search(request.customerId(), request.receiverPhone(), request.page(), request.pageSize())
                .map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CustomerAddressResponse> searchCustomerAddressResponsesForAdmin(CustomerAddressSearchRequest request) {
        return search(request);
    }

    @Transactional
    public CustomerAddressResponse update(UUID id, UpdateCustomerAddressRequest request) {
        CustomerAddress address = findActiveById(id);
        Customer customer = customerService.findActiveById(request.customerId());
        mapper.updateEntity(address, request, customer);
        normalizeAddress(address);
        if (Boolean.TRUE.equals(address.getDefaultAddress())) {
            clearDefaultAddress(request.customerId(), id);
        }
        return mapper.toResponse(repository.save(address));
    }

    @Transactional
    public CustomerAddressResponse updateCustomerAddress(UUID id, UpdateCustomerAddressRequest request) {
        return update(id, request);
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
    public CustomerAddressResponse setDefaultCustomerAddress(UUID id) {
        return setDefaultResponse(id);
    }

    @Transactional
    public void delete(UUID id) {
        CustomerAddress address = findActiveById(id);
        UUID customerId = address.getCustomer().getId();
        boolean wasDefault = Boolean.TRUE.equals(address.getDefaultAddress());
        address.setDeletedAt(OffsetDateTime.now());
        address.setDefaultAddress(false);
        repository.save(address);
        if (wasDefault) {
            promoteFallbackDefault(customerId);
        }
    }

    @Transactional(readOnly = true)
    public void validateForCheckout(UUID addressId, UUID customerId) {
        CustomerAddress address = findActiveById(addressId);
        if (customerId != null && !address.getCustomer().getId().equals(customerId)) {
            throw new BusinessException(ErrorCode.CUSTOMER_ADDRESS_NOT_FOUND, "Address does not belong to customer: " + customerId);
        }

        validateAddress(address);
    }

    @Transactional(readOnly = true)
    public CustomerAddress resolveForCheckout(UUID addressId, UUID customerId) {
        if (addressId != null) {
            CustomerAddress address = findActiveById(addressId);
            if (customerId == null) {
                throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Customer context is required when addressId is provided");
            }
            if (!address.getCustomer().getId().equals(customerId)) {
                throw new BusinessException(ErrorCode.CUSTOMER_ADDRESS_NOT_FOUND, "Address does not belong to customer: " + customerId);
            }
            validateAddress(address);
            return address;
        }
        if (customerId == null) {
            return null;
        }
        CustomerAddress defaultAddress = repository.findByCustomerIdAndDefaultAddressTrueAndDeletedAtIsNull(customerId)
                .orElse(null);
        if (defaultAddress == null) {
            return null;
        }
        validateAddress(defaultAddress);
        return defaultAddress;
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

    private void promoteFallbackDefault(UUID customerId) {
        repository.findByCustomerIdAndDeletedAtIsNullOrderByCreatedAtAsc(customerId)
                .stream()
                .findFirst()
                .ifPresent(address -> {
                    address.setDefaultAddress(true);
                    repository.save(address);
                });
    }

    private void normalizeAddress(CustomerAddress address) {
        address.setReceiverPhone(contactNormalizationService.normalizePhone(address.getReceiverPhone()));
        address.setReceiverName(blankToNull(address.getReceiverName()));
        address.setProvince(blankToNull(address.getProvince()));
        address.setDistrict(blankToNull(address.getDistrict()));
        address.setWard(blankToNull(address.getWard()));
        address.setAddressLine(blankToNull(address.getAddressLine()));
    }

    private void validateAddress(CustomerAddress address) {
        if (address.getReceiverName() == null || address.getAddressLine() == null
                || address.getProvince() == null || address.getDistrict() == null || address.getWard() == null) {
            throw new BusinessException(ErrorCode.VALIDATION_ERROR, "Address is incomplete for checkout");
        }

        if (!phoneValidationService.isValid(address.getReceiverPhone())) {
            throw new BusinessException(ErrorCode.INVALID_CONTACT, "Receiver phone is invalid");
        }
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

}
