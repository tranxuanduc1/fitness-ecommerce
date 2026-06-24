package com.duc.commerce_core_service.customer.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.common.contact.ContactNormalizationService;
import com.duc.commerce_core_service.common.exception.BusinessException;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.common.exception.UnauthorizedException;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.request.CustomerSearchRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerResponse;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import com.duc.commerce_core_service.customer.mapper.CustomerMapper;
import com.duc.commerce_core_service.customer.repository.CustomerRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
public class CustomerService {

    private final CustomerRepository repository;
    private final CustomerMapper mapper;
    private final PaginationHelper paginationHelper;
    private final PasswordEncoder passwordEncoder;
    private final ContactNormalizationService contactNormalizationService;

    public CustomerService(
            CustomerRepository repository,
            CustomerMapper mapper,
            PaginationHelper paginationHelper,
            PasswordEncoder passwordEncoder,
            ContactNormalizationService contactNormalizationService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.contactNormalizationService = contactNormalizationService;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        validateUniqueContact(request.phone(), request.email(), null);
        Customer customer = mapper.toEntity(request);
        normalizeContact(customer);
        return mapper.toResponse(repository.save(customer));
    }

    @Transactional
    public CustomerResponse createCustomerProfile(CreateCustomerRequest request) {
        return create(request);
    }

    @Transactional
    public Customer create(String phone, String email, String fullName) {
        validateUniqueContact(phone, email, null);

        Customer customer = new Customer();
        customer.setPhone(normalizePhone(phone));
        customer.setEmail(normalizeEmail(email));
        customer.setFullName(fullName);
        customer.setStatus(CustomerStatus.ACTIVE);
        return repository.save(customer);
    }

    @Transactional
    public Customer register(String phone, String email, String fullName, String password) {
        validateUniqueContact(phone, email, null);
        Customer customer = new Customer();
        customer.setPhone(normalizePhone(phone));
        customer.setEmail(normalizeEmail(email));
        customer.setFullName(fullName);
        customer.setPasswordHash(passwordEncoder.encode(password));
        customer.setStatus(CustomerStatus.ACTIVE);
        return repository.save(customer);
    }

    @Transactional(readOnly = true)
    public Customer getById(UUID id) {
        return findActiveById(id);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getCustomerResponseById(UUID id) {
        return getResponseById(id);
    }

    @Transactional(readOnly = true)
    public CustomerResponse getResponseByPhone(String phone) {
        return mapper.toResponse(getByPhone(phone));
    }

    @Transactional(readOnly = true)
    public CustomerResponse getResponseByEmail(String email) {
        return mapper.toResponse(getByEmail(email));
    }

    @Transactional(readOnly = true)
    public Customer getByPhone(String phone) {
        return repository.findByPhoneAndDeletedAtIsNull(normalizePhone(phone))
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CUSTOMER_NOT_FOUND,
                        "Customer not found with phone: " + phone
                ));
    }

    @Transactional(readOnly = true)
    public Customer getByEmail(String email) {
        return repository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CUSTOMER_NOT_FOUND,
                        "Customer not found with email: " + email
                ));
    }

    @Transactional(readOnly = true)
    public Customer getActiveByIdentifierForAuth(String identifier) {
        Customer customer = repository.findByEmailOrPhoneForAuth(normalizeIdentifier(identifier))
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CUSTOMER_NOT_FOUND,
                        "Customer not found: " + identifier
                ));
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Customer is not active");
        }
        return customer;
    }

    @Transactional(readOnly = true)
    public Customer getActiveByIdForAuth(UUID id) {
        Customer customer = findActiveById(id);
        if (customer.getStatus() != CustomerStatus.ACTIVE) {
            throw new UnauthorizedException(ErrorCode.UNAUTHORIZED, "Customer is not active");
        }
        return customer;
    }

    @Transactional(readOnly = true)
    public Page<Customer> search(String keyword, CustomerStatus status, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(normalize(keyword), status, pageable);
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> search(CustomerSearchRequest request) {
        return search(request.keyword(), request.status(), request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> searchCustomerResponsesForAdmin(CustomerSearchRequest request) {
        return search(request);
    }

    @Transactional
    public Customer update(UUID id, String phone, String email, String fullName) {
        Customer customer = findActiveById(id);
        validateUniqueContact(phone, email, id);

        customer.setPhone(normalizePhone(phone));
        customer.setEmail(normalizeEmail(email));
        customer.setFullName(fullName);
        return repository.save(customer);
    }

    @Transactional
    public CustomerResponse update(UUID id, UpdateCustomerRequest request) {
        Customer customer = findActiveById(id);
        validateUniqueContact(request.phone(), request.email(), id);
        mapper.updateEntity(customer, request);
        normalizeContact(customer);
        return mapper.toResponse(repository.save(customer));
    }

    @Transactional
    public CustomerResponse updateCustomerProfile(UUID id, UpdateCustomerRequest request) {
        return update(id, request);
    }

    @Transactional
    public CustomerResponse updateStatusResponse(UUID id, CustomerStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    @Transactional
    public Customer updateStatus(UUID id, CustomerStatus status) {
        Customer customer = findActiveById(id);
        transitionStatus(customer, status);
        return repository.save(customer);
    }

    @Transactional
    public void delete(UUID id) {
        Customer customer = findActiveById(id);
        customer.setDeletedAt(OffsetDateTime.now());
        repository.save(customer);
    }

    Customer findActiveById(UUID id) {
        return repository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.CUSTOMER_NOT_FOUND,
                        "Customer not found with id: " + id
                ));
    }

    private void validateUniqueContact(String phone, String email, UUID currentId) {
        String normalizedPhone = normalizePhone(phone);
        String normalizedEmail = normalizeEmail(email);

        if (normalizedPhone != null && repository.findByPhoneAndDeletedAtIsNull(normalizedPhone)
                .filter(customer -> !customer.getId().equals(currentId))
                .isPresent()) {
            throw new BusinessException(ErrorCode.CUSTOMER_ALREADY_EXISTS, "Customer phone already exists: " + normalizedPhone);
        }

        if (normalizedEmail != null && repository.findByEmailIgnoreCaseAndDeletedAtIsNull(normalizedEmail)
                .filter(customer -> !customer.getId().equals(currentId))
                .isPresent()) {
            throw new BusinessException(ErrorCode.CUSTOMER_ALREADY_EXISTS, "Customer email already exists: " + normalizedEmail);
        }
    }

    private void normalizeContact(Customer customer) {
        customer.setPhone(normalizePhone(customer.getPhone()));
        customer.setEmail(normalizeEmail(customer.getEmail()));
    }

    private String normalizePhone(String phone) {
        return contactNormalizationService.normalizePhone(phone);
    }

    private String normalizeEmail(String email) {
        return contactNormalizationService.normalizeEmail(email);
    }

    private String normalizeIdentifier(String identifier) {
        return contactNormalizationService.normalizeIdentifier(identifier);
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void transitionStatus(Customer customer, CustomerStatus target) {
        customer.getStatus().ensureCanTransitionTo(target, "customer " + customer.getId());
        customer.setStatus(target);
    }

}
