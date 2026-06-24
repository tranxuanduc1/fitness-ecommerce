package com.duc.commerce_core_service.cart.controller.admin;

import com.duc.commerce_core_service.cart.dto.request.CartSearchRequest;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Validated
@RestController
@RequestMapping("/api/v1/admin/commerce/carts")
public class AdminCartController {

    private final CartService service;

    public AdminCartController(CartService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('CART_READ')")
    public ApiResponse<CartResponse> getCartForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.getCartResponseById(id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('CART_READ')")
    public ApiResponse<PageResponse<CartResponse>> searchCartsForAdmin(
            @RequestParam(required = false) CartStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CartResponse> result = service.searchCartResponsesForAdmin(new CartSearchRequest(status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PatchMapping("/{id}/expire")
    @PreAuthorize("hasAuthority('CART_UPDATE')")
    public ApiResponse<CartResponse> expireCartForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.expireCartAndReturnResponse(id));
    }

    @PatchMapping("/{id}/checked-out")
    @PreAuthorize("hasAuthority('CART_UPDATE')")
    public ApiResponse<CartResponse> markCartCheckedOutForAdmin(@PathVariable UUID id) {
        return ApiResponse.success(service.markCartCheckedOutAndReturnResponse(id));
    }
}
