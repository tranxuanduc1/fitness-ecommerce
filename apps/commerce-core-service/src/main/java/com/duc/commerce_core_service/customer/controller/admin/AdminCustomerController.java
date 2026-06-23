package com.duc.commerce_core_service.customer.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.request.CustomerSearchRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerStatusRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerResponse;
import com.duc.commerce_core_service.customer.enums.CustomerStatus;
import com.duc.commerce_core_service.customer.service.CustomerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/customers")
public class AdminCustomerController {

    private final CustomerService service;

    public AdminCustomerController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerResponse> createCustomerForAdmin(@Valid @RequestBody CreateCustomerRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getCustomerForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getCustomerResponseById(id));
    }

    @GetMapping("/phone/{phone}")
    public ApiResponse<CustomerResponse> getCustomerByPhoneForAdmin(@PathVariable String phone) {
        return ApiResponse.success(service.getResponseByPhone(phone));
    }

    @GetMapping("/email/{email}")
    public ApiResponse<CustomerResponse> getCustomerByEmailForAdmin(@PathVariable String email) {
        return ApiResponse.success(service.getResponseByEmail(email));
    }

    @GetMapping
    public ApiResponse<PageResponse<CustomerResponse>> searchCustomersForAdmin(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CustomerResponse> result = service.searchCustomerResponsesForAdmin(new CustomerSearchRequest(keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CustomerResponse> updateCustomerForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<CustomerResponse> updateCustomerStatusForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomerForAdmin(@PathVariable UUID id) {
        service.delete(id);
    }
}
