package com.duc.commerce_core_service.lead.service;

import static com.duc.commerce_core_service.common.util.SearchUtils.normalize;

import com.duc.commerce_core_service.audit.service.AuditLogService;
import com.duc.commerce_core_service.common.exception.ErrorCode;
import com.duc.commerce_core_service.common.exception.ResourceNotFoundException;
import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.customer.service.CustomerService;
import com.duc.commerce_core_service.lead.dto.request.CreateLeadRequest;
import com.duc.commerce_core_service.lead.dto.request.LeadSearchRequest;
import com.duc.commerce_core_service.lead.dto.request.UpdateLeadRequest;
import com.duc.commerce_core_service.lead.dto.response.LeadResponse;
import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import com.duc.commerce_core_service.lead.mapper.LeadMapper;
import com.duc.commerce_core_service.lead.repository.LeadRepository;
import com.duc.commerce_core_service.common.pagination.PaginationHelper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class LeadService {

    private final LeadRepository repository;
    private final CustomerService customerService;
    private final LeadMapper mapper;
    private final PaginationHelper paginationHelper;
    private final AuditLogService auditLogService;

    @Autowired
    public LeadService(
            LeadRepository repository,
            CustomerService customerService,
            LeadMapper mapper,
            PaginationHelper paginationHelper,
            AuditLogService auditLogService
    ) {
        this.paginationHelper = paginationHelper;
        this.repository = repository;
        this.customerService = customerService;
        this.mapper = mapper;
        this.auditLogService = auditLogService;
    }

    public LeadService(LeadRepository repository, CustomerService customerService, LeadMapper mapper, PaginationHelper paginationHelper) {
        this(repository, customerService, mapper, paginationHelper, null);
    }

    @Transactional
    public LeadResponse create(CreateLeadRequest request) {
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        return mapper.toResponse(repository.save(mapper.toEntity(request, customer)));
    }

    @Transactional
    public LeadResponse createCustomerLead(CreateLeadRequest request) {
        return create(request);
    }

    @Transactional
    public Lead create(
            UUID customerId,
            String fullName,
            String phone,
            String email,
            String productCode,
            String message,
            String utmSource,
            String utmMedium,
            String utmCampaign
    ) {
        Customer customer = customerId == null ? null : customerService.getById(customerId);

        Lead lead = new Lead();
        lead.setCustomer(customer);
        lead.setFullName(fullName);
        lead.setPhone(phone);
        lead.setEmail(email);
        lead.setProductCode(productCode);
        lead.setMessage(message);
        lead.setUtmSource(utmSource);
        lead.setUtmMedium(utmMedium);
        lead.setUtmCampaign(utmCampaign);
        lead.setStatus(LeadStatus.NEW);
        return repository.save(lead);
    }

    @Transactional(readOnly = true)
    public Lead getById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        ErrorCode.LEAD_NOT_FOUND,
                        "Lead not found with id: " + id
                ));
    }

    @Transactional(readOnly = true)
    public LeadResponse getResponseById(UUID id) {
        return mapper.toResponse(getById(id));
    }

    @Transactional(readOnly = true)
    public Page<Lead> search(UUID customerId, LeadStatus status, String phone, String email, String productCode, Integer page, Integer pageSize) {
        Pageable pageable = pageable(page, pageSize);

        return repository.search(
                customerId,
                status,
                normalize(phone),
                normalize(email),
                normalize(productCode),
                pageable
        );
    }

    @Transactional(readOnly = true)
    public Page<LeadResponse> search(LeadSearchRequest request) {
        return search(request.customerId(), request.status(), request.phone(), request.email(), request.productCode(),
                request.page(), request.pageSize()).map(mapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<LeadResponse> searchLeadResponsesForAdmin(LeadSearchRequest request) {
        return search(request);
    }

    @Transactional
    public LeadResponse update(UUID id, UpdateLeadRequest request) {
        Lead lead = getById(id);
        Map<String, Object> before = snapshot(lead);
        Customer customer = request.customerId() == null ? null : customerService.getById(request.customerId());
        mapper.updateEntity(lead, request, customer);
        Lead saved = repository.save(lead);
        recordAudit("LEAD_UPDATED", "Lead", saved.getId(), before, snapshot(saved));
        return mapper.toResponse(saved);
    }

    @Transactional
    public Lead updateStatus(UUID id, LeadStatus status) {
        Lead lead = getById(id);
        Map<String, Object> before = snapshot(lead);
        transitionStatus(lead, status);
        Lead saved = repository.save(lead);
        recordAudit("LEAD_STATUS_UPDATED", "Lead", saved.getId(), before, snapshot(saved));
        return saved;
    }

    @Transactional
    public LeadResponse updateStatusResponse(UUID id, LeadStatus status) {
        return mapper.toResponse(updateStatus(id, status));
    }

    private Pageable pageable(Integer page, Integer pageSize) {
        return paginationHelper.pageable(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private void transitionStatus(Lead lead, LeadStatus target) {
        lead.getStatus().ensureCanTransitionTo(target, "lead " + lead.getId());
        lead.setStatus(target);
    }

    private Map<String, Object> snapshot(Lead lead) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", lead.getId());
        data.put("customerId", lead.getCustomer() == null ? null : lead.getCustomer().getId());
        data.put("fullName", lead.getFullName());
        data.put("phone", lead.getPhone());
        data.put("email", lead.getEmail());
        data.put("productCode", lead.getProductCode());
        data.put("status", lead.getStatus());
        return data;
    }

    private void recordAudit(String action, String resourceType, UUID resourceId, Object before, Object after) {
        if (auditLogService != null) {
            auditLogService.recordAdminAction(action, resourceType, resourceId, before, after);
        }
    }

}
