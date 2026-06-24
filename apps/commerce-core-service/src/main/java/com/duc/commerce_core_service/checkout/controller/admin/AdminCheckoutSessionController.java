package com.duc.commerce_core_service.checkout.controller.admin;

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
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/checkout-sessions")
public class AdminCheckoutSessionController {

    private final CheckoutSessionService service;

    public AdminCheckoutSessionController(CheckoutSessionService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_UPDATE')")
    public ApiResponse<CheckoutSessionResponse> createCheckoutSessionForAdmin(@Valid @RequestBody CreateCheckoutSessionRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @PostMapping("/prepare")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_UPDATE')")
    public ApiResponse<CheckoutSessionResponse> prepareCheckoutForAdmin(@Valid @RequestBody PrepareCheckoutRequest request) {
        return ApiResponse.success(service.prepareCheckout(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_READ')")
    public ApiResponse<CheckoutSessionResponse> getCheckoutSessionForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getCheckoutSessionResponseById(id));
    }

    @GetMapping("/code/{sessionCode}")
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_READ')")
    public ApiResponse<CheckoutSessionResponse> getCheckoutSessionByCodeForAdmin(@PathVariable String sessionCode) {
        return ApiResponse.success(service.getCheckoutSessionResponseByCode(sessionCode));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_READ')")
    public ApiResponse<PageResponse<CheckoutSessionResponse>> searchCheckoutSessionsForAdmin(
            @RequestParam(required = false) UUID cartId,
            @RequestParam(required = false) UUID customerId,
            @RequestParam(required = false) CheckoutSessionStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CheckoutSessionResponse> result = service.searchCheckoutSessionsForAdmin(new CheckoutSessionSearchRequest(
                cartId, customerId, status, page, pageSize
        ));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}/reserve")
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_UPDATE')")
    public ApiResponse<CheckoutSessionResponse> reserveCheckoutSessionForAdmin(
            @PathVariable UUID id,
            @Valid @RequestBody ReserveCheckoutSessionRequest request
    ) {
        return ApiResponse.success(service.reserveCheckoutSession(id, request));
    }

    @PatchMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_UPDATE')")
    public ApiResponse<CheckoutSessionResponse> completeCheckoutSessionForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.completeCheckoutSessionAndReturnResponse(id));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_UPDATE')")
    public ApiResponse<CheckoutSessionResponse> cancelCheckoutSessionForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.cancelCheckoutSessionAndReturnResponse(id));
    }

    @PatchMapping("/{id}/expire")
    @PreAuthorize("hasAuthority('CHECKOUT_SESSION_UPDATE')")
    public ApiResponse<CheckoutSessionResponse> expireCheckoutSessionForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.expireCheckoutSessionAndReturnResponse(id));
    }
}
