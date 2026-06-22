package com.duc.commerce_core_service.customer.controller;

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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/commerce/customers")
public class CustomerController {

    private final CustomerService service;

    public CustomerController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerResponse> create(@Valid @RequestBody CreateCustomerRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/phone/{phone}")
    public ApiResponse<CustomerResponse> getByPhone(@PathVariable String phone) {
        return ApiResponse.success(service.getResponseByPhone(phone));
    }

    @GetMapping("/email/{email}")
    public ApiResponse<CustomerResponse> getByEmail(@PathVariable String email) {
        return ApiResponse.success(service.getResponseByEmail(email));
    }

    @GetMapping
    public ApiResponse<PageResponse<CustomerResponse>> search(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) CustomerStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<CustomerResponse> result = service.search(new CustomerSearchRequest(keyword, status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CustomerResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<CustomerResponse> updateStatus(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerStatusRequest request
    ) {
        return ApiResponse.success(service.updateStatusResponse(id, request.status()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
