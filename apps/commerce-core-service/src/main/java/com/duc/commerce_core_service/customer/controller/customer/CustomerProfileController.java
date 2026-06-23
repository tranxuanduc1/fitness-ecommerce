package com.duc.commerce_core_service.customer.controller.customer;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerResponse;
import com.duc.commerce_core_service.customer.service.CustomerService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/customer/commerce/customers")
public class CustomerProfileController {

    private final CustomerService service;

    public CustomerProfileController(CustomerService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerResponse> createCustomerProfile(@Valid @RequestBody CreateCustomerRequest request) {
        return ApiResponse.success(service.createCustomerProfile(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerResponse> getCustomerProfile(@PathVariable UUID id) {
        return ApiResponse.success(service.getCustomerResponseById(id));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CustomerResponse> updateCustomerProfile(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerRequest request
    ) {
        return ApiResponse.success(service.updateCustomerProfile(id, request));
    }
}
