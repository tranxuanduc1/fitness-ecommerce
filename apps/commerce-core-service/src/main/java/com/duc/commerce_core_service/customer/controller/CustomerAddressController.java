package com.duc.commerce_core_service.customer.controller;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.request.CustomerAddressSearchRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerAddressResponse;
import com.duc.commerce_core_service.customer.service.CustomerAddressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/commerce/customer-addresses")
public class CustomerAddressController {

    private final CustomerAddressService service;

    public CustomerAddressController(CustomerAddressService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerAddressResponse> create(@Valid @RequestBody CreateCustomerAddressRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerAddressResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<CustomerAddressResponse>> listByCustomer(@PathVariable UUID customerId) {
        return ApiResponse.success(service.listResponseByCustomer(customerId));
    }

    @GetMapping
    public ApiResponse<PageResponse<CustomerAddressResponse>> search(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) String receiverPhone,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", defaultValue = "20") @Min(1) @Max(100) Integer pageSize
    ) {
        Page<CustomerAddressResponse> result = service.search(new CustomerAddressSearchRequest(
                customerId, receiverPhone, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CustomerAddressResponse> update(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerAddressRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/default")
    public ApiResponse<CustomerAddressResponse> setDefault(@PathVariable UUID id) {
        return ApiResponse.success(service.setDefaultResponse(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable UUID id) {
        service.delete(id);
    }
}
