package com.duc.commerce_core_service.cart.controller;

import com.duc.commerce_core_service.cart.dto.request.*;
import com.duc.commerce_core_service.cart.dto.response.CartItemResponse;
import com.duc.commerce_core_service.cart.dto.response.CartResponse;
import com.duc.commerce_core_service.cart.enums.CartStatus;
import com.duc.commerce_core_service.cart.service.CartService;
import com.duc.commerce_core_service.common.api.ApiResponse;
import com.duc.commerce_core_service.common.api.PageResponse;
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
@RequestMapping("/api/v1/commerce/carts")
public class CartController {

    private final CartService service;

    public CartController(CartService service) {
        this.service = service;
    }

    @PostMapping("/customer")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateCustomerCart(@Valid @RequestBody CreateCustomerCartRequest request) {
        return ApiResponse.success(service.getOrCreateCustomerCart(request));
    }

    @PostMapping("/guest")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateGuestCart(@Valid @RequestBody CreateGuestCartRequest request) {
        return ApiResponse.success(service.getOrCreateGuestCart(request));
    }

    @PostMapping("/get-or-create")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<CartResponse> getOrCreateCart(@RequestBody GetOrCreateCartRequest request) {
        return ApiResponse.success(service.getOrCreateCart(request));
    }

    @PostMapping("/items")
    public ApiResponse<CartResponse> addItem(@Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.success(service.addItem(request));
    }

    @PostMapping("/merge-guest")
    public ApiResponse<CartResponse> mergeGuestCart(@Valid @RequestBody MergeGuestCartRequest request) {
        return ApiResponse.success(service.mergeGuestCart(request));
    }

    @GetMapping("/{id}")
    public ApiResponse<CartResponse> getById(@PathVariable UUID id) {
        return ApiResponse.success(service.getResponseById(id));
    }

    @GetMapping("/{id}/items")
    public ApiResponse<List<CartItemResponse>> listItems(@PathVariable UUID id) {
        return ApiResponse.success(service.listItemResponses(id));
    }

    @GetMapping
    public ApiResponse<PageResponse<CartResponse>> search(
            @RequestParam(required = false) CartStatus status,
            @RequestParam(defaultValue = "1") @Min(1) Integer page,
            @RequestParam(name = "page_size", required = false) @Min(1) Integer pageSize
    ) {
        Page<CartResponse> result = service.search(new CartSearchRequest(status, page, pageSize));
        return ApiResponse.success(PageResponse.from(result));
    }

    @PostMapping("/{id}/items")
    public ApiResponse<CartResponse> addItem(@PathVariable UUID id, @Valid @RequestBody AddCartItemRequest request) {
        return ApiResponse.success(service.addItem(id, request));
    }

    @PatchMapping("/{id}/items")
    public ApiResponse<CartResponse> updateItemQuantity(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateCartItemQuantityRequest request
    ) {
        return ApiResponse.success(service.updateItemQuantity(id, request));
    }

    @PatchMapping("/{id}/items/{itemId}")
    public ApiResponse<CartResponse> updateItemQuantityById(
            @PathVariable UUID id,
            @PathVariable UUID itemId,
            @RequestBody UpdateCartItemByIdRequest request
    ) {
        return ApiResponse.success(service.updateQuantity(itemId, request));
    }

    @DeleteMapping("/{id}/items/{skuId}")
    public ApiResponse<CartResponse> removeItem(@PathVariable UUID id, @PathVariable UUID skuId) {
        return ApiResponse.success(service.removeItemResponse(id, skuId));
    }

    @DeleteMapping("/items/{itemId}")
    public ApiResponse<CartResponse> removeItem(@PathVariable UUID itemId) {
        return ApiResponse.success(service.removeItem(itemId));
    }

    @PatchMapping("/{id}/coupon")
    public ApiResponse<CartResponse> applyCoupon(@PathVariable UUID id, @Valid @RequestBody ApplyCouponRequest request) {
        return ApiResponse.success(service.applyCoupon(id, request));
    }

    @DeleteMapping("/{id}/coupon")
    public ApiResponse<CartResponse> clearCoupon(@PathVariable UUID id) {
        return ApiResponse.success(service.clearCouponResponse(id));
    }

    @PatchMapping("/{id}/expire")
    public ApiResponse<CartResponse> expire(@PathVariable UUID id) {
        return ApiResponse.success(service.expireResponse(id));
    }

    @PatchMapping("/{id}/checked-out")
    public ApiResponse<CartResponse> markCheckedOut(@PathVariable UUID id) {
        return ApiResponse.success(service.markCheckedOutResponse(id));
    }
}
