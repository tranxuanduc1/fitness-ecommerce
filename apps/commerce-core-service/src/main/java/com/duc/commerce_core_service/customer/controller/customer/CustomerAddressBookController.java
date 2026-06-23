package com.duc.commerce_core_service.customer.controller.customer;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerAddressResponse;
import com.duc.commerce_core_service.customer.service.CustomerAddressService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/customer/commerce/customer-addresses")
public class CustomerAddressBookController {

    private final CustomerAddressService service;

    public CustomerAddressBookController(CustomerAddressService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerAddressResponse> createCustomerAddress(
            @Valid @RequestBody CreateCustomerAddressRequest request
    ) {
        return ApiResponse.success(service.createCustomerAddress(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerAddressResponse> getCustomerAddress(@PathVariable UUID id) {
        return ApiResponse.success(service.getCustomerAddressResponseById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<CustomerAddressResponse>> listCustomerAddresses(@PathVariable UUID customerId) {
        return ApiResponse.success(service.listCustomerAddressResponses(customerId));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CustomerAddressResponse> updateCustomerAddress(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerAddressRequest request
    ) {
        return ApiResponse.success(service.updateCustomerAddress(id, request));
    }

    @PatchMapping("/{id}/default")
    public ApiResponse<CustomerAddressResponse> setDefaultCustomerAddress(@PathVariable UUID id) {
        return ApiResponse.success(service.setDefaultCustomerAddress(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomerAddress(@PathVariable UUID id) {
        service.delete(id);
    }
}
