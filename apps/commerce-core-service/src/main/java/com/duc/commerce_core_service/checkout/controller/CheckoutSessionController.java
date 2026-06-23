package com.duc.commerce_core_service.checkout.controller;

import com.duc.commerce_core_service.checkout.dto.request.CheckoutSessionSearchRequest;
import com.duc.commerce_core_service.checkout.dto.request.CreateCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.request.PrepareCheckoutRequest;
import com.duc.commerce_core_service.checkout.dto.request.ReserveCheckoutSessionRequest;
import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.enums.CheckoutSessionStatus;
import com.duc.commerce_core_service.checkout.service.CheckoutSessionService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/commerce/checkout-sessions")
public class CheckoutSessionController {

    private final CheckoutSessionService service;

    public CheckoutSessionController(CheckoutSessionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CheckoutSessionResponse> create(@Valid @RequestBody CreateCheckoutSessionRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @PostMapping("/prepare")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CheckoutSessionResponse> prepare(@Valid @RequestBody PrepareCheckoutRequest request) {
        return ApiResponse.success(service.prepareCheckout(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CheckoutSessionResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/code/{sessionCode}")
    public ApiResponse<CheckoutSessionResponse> getBySessionCode(@PathVariable String sessionCode) {
        return ApiResponse.success(service.getResponseBySessionCode(sessionCode));
    }

    @GetMapping
    public ApiResponse<PageResponse<CheckoutSessionResponse>> search(
            @RequestParam(required = false) UUID cartId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) CheckoutSessionStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CheckoutSessionResponse> result = service.search(new CheckoutSessionSearchRequest(
                cartId, customerId, status, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}/reserve")
    public ApiResponse<CheckoutSessionResponse> reserve(
            @PathVariable UUID id,
            @Valid @RequestBody ReserveCheckoutSessionRequest request
    ) {
        return ApiResponse.success(service.reserve(id, request));
    }

    @PatchMapping("/{id}/complete")
    public ApiResponse<CheckoutSessionResponse> complete(@PathVariable UUID id) {
        return ApiResponse.success(service.completeResponse(id));
    }

    @PatchMapping("/{id}/cancel")
    public ApiResponse<CheckoutSessionResponse> cancel(@PathVariable UUID id) {
        return ApiResponse.success(service.cancelResponse(id));
    }

    @PatchMapping("/{id}/expire")
    public ApiResponse<CheckoutSessionResponse> expire(@PathVariable UUID id) {
        return ApiResponse.success(service.expireResponse(id));
    }
}
