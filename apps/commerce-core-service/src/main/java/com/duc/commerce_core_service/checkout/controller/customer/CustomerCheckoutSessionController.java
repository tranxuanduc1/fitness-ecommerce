package com.duc.commerce_core_service.checkout.controller.customer;

import com.duc.commerce_core_service.checkout.dto.request.PrepareCheckoutRequest;
import com.duc.commerce_core_service.checkout.dto.request.ReserveCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.service.CheckoutSessionService;
import com.duc.commerce_core_service.common.api.ApiResponse;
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
@RequestMapping("/api/v1/customer/commerce/checkout-sessions")
public class CustomerCheckoutSessionController {

    private final CheckoutSessionService service;

    public CustomerCheckoutSessionController(CheckoutSessionService service) {
        this.service = service;
    }

    @PostMapping("/prepare")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CheckoutSessionResponse> prepareCheckout(@Valid @RequestBody PrepareCheckoutRequest request) {
        return ApiResponse.success(service.prepareCheckout(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CheckoutSessionResponse> getCustomerCheckoutSession(@PathVariable UUID id) {
        return ApiResponse.success(service.getCheckoutSessionResponseById(id));
    }

    @GetMapping("/code/{sessionCode}")
    public ApiResponse<CheckoutSessionResponse> getCustomerCheckoutSessionByCode(@PathVariable String sessionCode) {
        return ApiResponse.success(service.getCheckoutSessionResponseByCode(sessionCode));
    }

    @PatchMapping("/{id}/reserve")
    public ApiResponse<CheckoutSessionResponse> reserveCustomerCheckoutSession(
            @PathVariable UUID id,
            @Valid @RequestBody ReserveCheckoutSessionRequest request
    ) {
        return ApiResponse.success(service.reserveCheckoutSession(id, request));
    }
}
