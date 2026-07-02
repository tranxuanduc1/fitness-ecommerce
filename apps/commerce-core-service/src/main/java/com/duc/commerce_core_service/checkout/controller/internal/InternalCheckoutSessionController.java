package com.duc.commerce_core_service.checkout.controller.internal;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.duc.commerce_core_service.checkout.dto.response.CheckoutSessionResponse;
import com.duc.commerce_core_service.checkout.dto.response.InternalCheckoutOrderSnapshotResponse;
import com.duc.commerce_core_service.checkout.service.CheckoutSessionService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.internal.InternalApiGuard;

@RestController
@RequestMapping("/api/v1/internal/commerce/checkout-sessions")
public class InternalCheckoutSessionController {

    private final CheckoutSessionService checkoutSessionService;
    private final InternalApiGuard internalApiGuard;

    public InternalCheckoutSessionController(
            CheckoutSessionService checkoutSessionService,
            InternalApiGuard internalApiGuard
    ) {
        this.checkoutSessionService = checkoutSessionService;
        this.internalApiGuard = internalApiGuard;
    }

    @GetMapping("/{id}/order-snapshot")
    public ApiResponse<InternalCheckoutOrderSnapshotResponse> getOrderSnapshot(
            @PathVariable UUID id,
            @RequestHeader("X-Internal-Token") String internalToken
    ) {
        internalApiGuard.ensureAuthorized(internalToken);
        return ApiResponse.success(checkoutSessionService.getOrderSnapshot(id));
    }

    @PatchMapping("/{id}/complete")
    public ApiResponse<CheckoutSessionResponse> complete(
            @PathVariable UUID id,
            @RequestHeader("X-Internal-Token") String internalToken
    ) {
        internalApiGuard.ensureAuthorized(internalToken);
        return ApiResponse.success(checkoutSessionService.completeCheckoutSessionAndReturnResponse(id));
    }

    @PatchMapping("/{id}/cancel")
    public ApiResponse<CheckoutSessionResponse> cancel(
            @PathVariable UUID id,
            @RequestHeader("X-Internal-Token") String internalToken
    ) {
        internalApiGuard.ensureAuthorized(internalToken);
        return ApiResponse.success(checkoutSessionService.cancelCheckoutSessionAndReturnResponse(id));
    }

    @PatchMapping("/{id}/expire")
    public ApiResponse<CheckoutSessionResponse> expire(
            @PathVariable UUID id,
            @RequestHeader("X-Internal-Token") String internalToken
    ) {
        internalApiGuard.ensureAuthorized(internalToken);
        return ApiResponse.success(checkoutSessionService.expireCheckoutSessionAndReturnResponse(id));
    }
}
