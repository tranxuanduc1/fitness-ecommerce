package com.duc.commerce_core_service.lead.controller.customer;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.lead.dto.request.CreateLeadRequest;
import com.duc.commerce_core_service.lead.dto.response.LeadResponse;
import com.duc.commerce_core_service.lead.service.LeadService;
import jakarta.validation.Valid;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/v1/customer/commerce/leads")
public class CustomerLeadController {

    private final LeadService service;

    public CustomerLeadController(LeadService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<LeadResponse> createCustomerLead(@Valid @RequestBody CreateLeadRequest request, HttpServletRequest servletRequest) {
        return ApiResponse.success(service.createCustomerLead(request, servletRequest.getRemoteAddr()));
    }
}
