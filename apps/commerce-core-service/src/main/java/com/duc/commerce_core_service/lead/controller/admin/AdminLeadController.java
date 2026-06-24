package com.duc.commerce_core_service.lead.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.lead.dto.request.CreateLeadRequest;
import com.duc.commerce_core_service.lead.dto.request.LeadSearchRequest;
import com.duc.commerce_core_service.lead.dto.request.UpdateLeadRequest;
import com.duc.commerce_core_service.lead.dto.request.UpdateLeadStatusRequest;
import com.duc.commerce_core_service.lead.dto.response.LeadResponse;
import com.duc.commerce_core_service.lead.enums.LeadStatus;
import com.duc.commerce_core_service.lead.service.LeadService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/leads")
public class AdminLeadController {

    private final LeadService service;

    public AdminLeadController(LeadService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('LEAD_UPDATE')")
    public ApiResponse<LeadResponse> createLeadForAdmin(@Valid @RequestBody CreateLeadRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('LEAD_READ')")
    public ApiResponse<LeadResponse> getLeadForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('LEAD_READ')")
    public ApiResponse<PageResponse<LeadResponse>> searchLeadsForAdmin(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) LeadStatus status,
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String productCode,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<LeadResponse> result = service.searchLeadResponsesForAdmin(new LeadSearchRequest(
                customerId, status, phone, email, productCode, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('LEAD_UPDATE')")
    public ApiResponse<LeadResponse> updateLeadForAdmin(@PathVariable UUID id, @Valid @RequestBody UpdateLeadRequest request) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('LEAD_STATUS_UPDATE')")
    public ApiResponse<LeadResponse> updateLeadStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateLeadStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }
}
