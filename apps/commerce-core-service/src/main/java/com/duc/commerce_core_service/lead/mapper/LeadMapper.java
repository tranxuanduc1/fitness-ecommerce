package com.duc.commerce_core_service.lead.mapper;

import com.duc.commerce_core_service.customer.entity.Customer;
import com.duc.commerce_core_service.lead.dto.request.CreateLeadRequest;
import com.duc.commerce_core_service.lead.dto.request.UpdateLeadRequest;
import com.duc.commerce_core_service.lead.dto.response.LeadResponse;
import com.duc.commerce_core_service.lead.entity.Lead;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import org.springframework.stereotype.Component;

@Component
public class LeadMapper {

    public Lead toEntity(CreateLeadRequest request, Customer customer) {
        Lead lead = new Lead();
        lead.setCustomer(customer);
        lead.setStatus(LeadStatus.NEW);
        apply(lead, request.fullName(), request.phone(), request.email(), request.productCode(),
                request.message(), request.utmSource(), request.utmMedium(), request.utmCampaign());
        return lead;
    }

    public void updateEntity(Lead lead, UpdateLeadRequest request, Customer customer) {
        lead.setCustomer(customer);
        apply(lead, request.fullName(), request.phone(), request.email(), request.productCode(),
                request.message(), request.utmSource(), request.utmMedium(), request.utmCampaign());
    }

    public LeadResponse toResponse(Lead lead) {
        return new LeadResponse(
                lead.getId(),
                lead.getCustomer() == null ? null : lead.getCustomer().getId(),
                lead.getFullName(),
                lead.getPhone(),
                lead.getEmail(),
                lead.getProductCode(),
                lead.getMessage(),
                lead.getStatus(),
                lead.getAssignedSalesCode(),
                lead.getUtmSource(),
                lead.getUtmMedium(),
                lead.getUtmCampaign(),
                lead.getCreatedAt(),
                lead.getUpdatedAt()
        );
    }

    private void apply(Lead lead, String fullName, String phone, String email, String productCode,
                       String message, String utmSource, String utmMedium, String utmCampaign) {
        lead.setFullName(fullName);
        lead.setPhone(phone);
        lead.setEmail(email);
        lead.setProductCode(productCode);
        lead.setMessage(message);
        lead.setUtmSource(utmSource);
        lead.setUtmMedium(utmMedium);
        lead.setUtmCampaign(utmCampaign);
    }
}
