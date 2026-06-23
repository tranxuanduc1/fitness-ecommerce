package com.duc.commerce_core_service.customer.controller.admin;

import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import com.duc.commerce_core_service.customer.dto.request.CreateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.request.CustomerAddressSearchRequest;
import com.duc.commerce_core_service.customer.dto.request.UpdateCustomerAddressRequest;
import com.duc.commerce_core_service.customer.dto.response.CustomerAddressResponse;
import com.duc.commerce_core_service.customer.service.CustomerAddressService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/customer-addresses")
public class AdminCustomerAddressController {

    private final CustomerAddressService service;

    public AdminCustomerAddressController(CustomerAddressService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CustomerAddressResponse> createCustomerAddressForAdmin(@Valid @RequestBody CreateCustomerAddressRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CustomerAddressResponse> getCustomerAddressForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getCustomerAddressResponseById(id));
    }

    @GetMapping("/customer/{customerId}")
    public ApiResponse<List<CustomerAddressResponse>> listCustomerAddressesForAdmin(@PathVariable UUID customerId) {
        return ApiResponse.success(service.listCustomerAddressResponses(customerId));
    }

    @GetMapping
    public ApiResponse<PageResponse<CustomerAddressResponse>> searchCustomerAddressesForAdmin(
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) String receiverPhone,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CustomerAddressResponse> result = service.searchCustomerAddressResponsesForAdmin(new CustomerAddressSearchRequest(
                customerId, receiverPhone, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}")
    public ApiResponse<CustomerAddressResponse> updateCustomerAddressForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCustomerAddressRequest request
    ) {
        return ApiResponse.success(service.update(id, request));
    }

    @PatchMapping("/{id}/default")
    public ApiResponse<CustomerAddressResponse> setDefaultCustomerAddressForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.setDefaultCustomerAddress(id));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCustomerAddressForAdmin(@PathVariable UUID id) {
        service.delete(id);
    }
}
